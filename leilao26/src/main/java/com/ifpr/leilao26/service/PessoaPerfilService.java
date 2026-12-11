package com.ifpr.leilao26.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifpr.leilao26.enums.TipoPerfil;
import com.ifpr.leilao26.exception.ConflitoException;
import com.ifpr.leilao26.exception.RecursoNaoEncontradoException;
import com.ifpr.leilao26.exception.RegraNegocioException;
import com.ifpr.leilao26.model.Perfil;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.model.PessoaPerfil;
import com.ifpr.leilao26.repository.PerfilRepository;
import com.ifpr.leilao26.repository.PessoaPerfilRepository;
import com.ifpr.leilao26.repository.PessoaRepository;

@Service
public class PessoaPerfilService {

    @Autowired
    private PessoaPerfilRepository repo;

    @Autowired
    private PessoaRepository pessoaRepo;

    @Autowired
    private PerfilRepository perfilRepo;

    public List<PessoaPerfil> buscarPorPessoa(Long pessoaId) {
        if (!pessoaRepo.existsById(pessoaId)) {
            throw new RecursoNaoEncontradoException("Pessoa não encontrada.");
        }
        return repo.findByPessoaId(pessoaId);
    }

    public List<PessoaPerfil> buscarPorPerfil(Long perfilId) {
        if (!perfilRepo.existsById(perfilId)) {
            throw new RecursoNaoEncontradoException("Perfil não encontrado.");
        }
        return repo.findByPerfilId(perfilId);
    }

    @Transactional
    public PessoaPerfil atribuirPerfil(Long pessoaId, Long perfilId) {
        Pessoa pessoa = pessoaRepo.findById(pessoaId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Pessoa não encontrada."));
        Perfil perfil = perfilRepo.findById(perfilId)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Perfil não encontrado."));

        if (repo.existsByPessoaIdAndPerfilId(pessoaId, perfilId)) {
            throw new ConflitoException("Esta pessoa já possui o perfil " + perfil.getTipo() + ".");
        }

        PessoaPerfil pessoaPerfil = new PessoaPerfil();
        pessoaPerfil.setPessoa(pessoa);
        pessoaPerfil.setPerfil(perfil);
        return repo.save(pessoaPerfil);
    }

    @Transactional
    public void removerPerfil(Long id, Pessoa solicitante) {
        PessoaPerfil vinculo = repo.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Vínculo de perfil não encontrado."));

        boolean removendoProprioAdmin = vinculo.getPessoa().getId().equals(solicitante.getId())
            && vinculo.getPerfil().getTipo() == TipoPerfil.ADMIN;
        if (removendoProprioAdmin) {
            throw new RegraNegocioException("Você não pode remover o seu próprio perfil de ADMIN.");
        }

        repo.delete(vinculo);
    }

    @Transactional
    public void tornarVendedor(Long pessoaId) {
        List<PessoaPerfil> vinculos = repo.findByPessoaId(pessoaId);

        boolean jaEhVendedor = vinculos.stream()
            .anyMatch(v -> v.getPerfil().getTipo() == TipoPerfil.VENDEDOR);
        if (jaEhVendedor) {
            return;
        }

        vinculos.stream()
            .filter(v -> v.getPerfil().getTipo() == TipoPerfil.COMPRADOR)
            .findFirst()
            .ifPresent(vinculoComprador -> {
                Perfil vendedor = perfilRepo.findByTipo(TipoPerfil.VENDEDOR)
                    .orElseThrow(() -> new IllegalStateException(
                        "Perfil VENDEDOR não está cadastrado no sistema."));
                vinculoComprador.setPerfil(vendedor);
                repo.save(vinculoComprador);
            });
    }
}
