package com.ifpr.leilao26.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifpr.leilao26.dto.PerfilRequestDTO;
import com.ifpr.leilao26.exception.ConflitoException;
import com.ifpr.leilao26.exception.RecursoNaoEncontradoException;
import com.ifpr.leilao26.model.Perfil;
import com.ifpr.leilao26.repository.PerfilRepository;
import com.ifpr.leilao26.repository.PessoaPerfilRepository;

@Service
public class PerfilService {

    @Autowired
    private PerfilRepository repo;

    @Autowired
    private PessoaPerfilRepository pessoaPerfilRepo;

    public List<Perfil> buscarTodos() {
        return repo.findAll(Sort.by("tipo"));
    }

    public Perfil buscarPorId(Long id) {
        return repo.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Perfil não encontrado."));
    }

    public long contarPessoas(Long perfilId) {
        return pessoaPerfilRepo.countByPerfilId(perfilId);
    }

    @Transactional
    public Perfil criarPerfil(PerfilRequestDTO dados) {
        if (repo.existsByTipo(dados.getTipo())) {
            throw new ConflitoException("Já existe um perfil do tipo " + dados.getTipo() + ".");
        }
        Perfil perfil = new Perfil();
        perfil.setTipo(dados.getTipo());
        return repo.save(perfil);
    }

    @Transactional
    public Perfil atualizarPerfil(Long id, PerfilRequestDTO dados) {
        Perfil existente = buscarPorId(id);
        if (existente.getTipo() == dados.getTipo()) {
            return existente;
        }
        if (repo.existsByTipoAndIdNot(dados.getTipo(), id)) {
            throw new ConflitoException("Já existe um perfil do tipo " + dados.getTipo() + ".");
        }
        if (contarPessoas(id) > 0) {
            throw new ConflitoException("Não é possível alterar um perfil que está atribuído a pessoas.");
        }
        existente.setTipo(dados.getTipo());
        return repo.save(existente);
    }

    @Transactional
    public void excluirPerfil(Long id) {
        Perfil perfil = buscarPorId(id);
        if (contarPessoas(id) > 0) {
            throw new ConflitoException("Não é possível excluir um perfil que está atribuído a pessoas.");
        }
        repo.delete(perfil);
    }
}
