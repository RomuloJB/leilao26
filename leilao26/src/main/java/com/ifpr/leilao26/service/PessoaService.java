package com.ifpr.leilao26.service;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ifpr.leilao26.dto.PessoaUpdateDTO;
import com.ifpr.leilao26.enums.TipoPerfil;
import com.ifpr.leilao26.exception.ConflitoException;
import com.ifpr.leilao26.exception.RecursoNaoEncontradoException;
import com.ifpr.leilao26.exception.RegraNegocioException;
import com.ifpr.leilao26.model.Perfil;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.model.PessoaPerfil;
import com.ifpr.leilao26.repository.LanceRepository;
import com.ifpr.leilao26.repository.LeilaoRepository;
import com.ifpr.leilao26.repository.PerfilRepository;
import com.ifpr.leilao26.repository.PessoaPerfilRepository;
import com.ifpr.leilao26.repository.PessoaRepository;
import com.ifpr.leilao26.repository.RefreshTokenRepository;

@Service
public class PessoaService {
    private static final int MINUTOS_VALIDADE_CODIGO = 15;

    private final SecureRandom random = new SecureRandom();

    private final BCryptPasswordEncoder bCryptPasswordEncoder;

    public PessoaService(BCryptPasswordEncoder bCryptPasswordEncoder) {
        this.bCryptPasswordEncoder = bCryptPasswordEncoder;
    }

    @Autowired private PessoaRepository repo;
    @Autowired private PerfilRepository perfilRepo;
    @Autowired private PessoaPerfilRepository pessoaPerfilRepo;
    @Autowired private RefreshTokenRepository refreshTokenRepo;
    @Autowired private LeilaoRepository leilaoRepo;
    @Autowired private LanceRepository lanceRepo;
    @Autowired private EmailService emailService;

    public List<Pessoa> buscar(String termo) {
        if (termo == null || termo.isBlank()) {
            return repo.findAllByOrderByUsernameAsc();
        }
        String valor = termo.trim();
        return repo.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrderByUsernameAsc(valor, valor);
    }

    public Pessoa buscarPorId(Long id) {
        return repo.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Pessoa não encontrada."));
    }

    @Transactional
    public Pessoa cadastrar(String username, String email, String senha) {
        garantirDadosUnicos(username, email, null);

        Perfil comprador = perfilRepo.findByTipo(TipoPerfil.COMPRADOR)
            .orElseThrow(() -> new IllegalStateException("Perfil COMPRADOR não está cadastrado no sistema."));

        Pessoa pessoa = new Pessoa();
        pessoa.setUsername(username);
        pessoa.setEmail(email);
        pessoa.setSenha(bCryptPasswordEncoder.encode(senha));
        Pessoa salva = repo.save(pessoa);

        PessoaPerfil vinculo = new PessoaPerfil();
        vinculo.setPessoa(salva);
        vinculo.setPerfil(comprador);
        pessoaPerfilRepo.save(vinculo);
        salva.setPerfis(new ArrayList<>(List.of(vinculo)));
        return salva;
    }

    @Transactional
    public Pessoa atualizarPessoa(Long id, PessoaUpdateDTO dados){
        Pessoa existente = buscarPorId(id);

        garantirDadosUnicos(dados.getUsername(), dados.getEmail(), id);
        existente.setUsername(dados.getUsername());
        existente.setEmail(dados.getEmail());
        return repo.save(existente);
    }

    @Transactional
    public void excluirPessoa(Long id){
        Pessoa pessoa = buscarPorId(id);

        if (leilaoRepo.existsByVendedorId(id) || lanceRepo.existsByPessoaId(id)) {
            throw new ConflitoException("Esta pessoa possui leilões ou lances registrados e não pode ser excluída.");
        }

        pessoaPerfilRepo.deleteAll(pessoaPerfilRepo.findByPessoaId(id));
        refreshTokenRepo.deleteAll(refreshTokenRepo.findByPessoaId(id));
        repo.delete(pessoa);
        repo.flush();
    }

    private void garantirDadosUnicos(String username, String email, Long idAtual) {
        Pessoa comMesmoUsername = repo.findByUsername(username);
        if (comMesmoUsername != null && !comMesmoUsername.getId().equals(idAtual)) {
            throw new ConflitoException("Este nome de usuário já está em uso.");
        }
        Pessoa comMesmoEmail = repo.findByEmail(email);
        if (comMesmoEmail != null && !comMesmoEmail.getId().equals(idAtual)) {
            throw new ConflitoException("Este e-mail já está cadastrado.");
        }
    }

    public void gerarCodigoRecuperacao(String email) {
        Pessoa pessoa = repo.findByEmail(email);
        if (pessoa == null) {
            return;
        }

        String codigo = String.valueOf(100000 + random.nextInt(900000));
        pessoa.setCodigoValidacao(codigo);
        pessoa.setValidadeCodigoValidacao(LocalDateTime.now().plusMinutes(MINUTOS_VALIDADE_CODIGO));
        repo.save(pessoa);

        emailService.enviarEmailRecuperacaoSenha(pessoa.getEmail(), pessoa.getUsername(), codigo, MINUTOS_VALIDADE_CODIGO);
    }

    public void alterarSenhaComCodigo(String email, String codigo, String novaSenha) {
        Pessoa pessoa = repo.findByEmail(email);

        boolean invalido = pessoa == null
            || pessoa.getCodigoValidacao() == null
            || !pessoa.getCodigoValidacao().equals(codigo)
            || pessoa.getValidadeCodigoValidacao().isBefore(LocalDateTime.now());

        if (invalido) {
            throw new RegraNegocioException("Código inválido ou expirado.");
        }

        pessoa.setSenha(bCryptPasswordEncoder.encode(novaSenha));
        pessoa.setCodigoValidacao(null);
        pessoa.setValidadeCodigoValidacao(null);
        repo.save(pessoa);
    }

    public void trocarSenha(Long idPessoa, String senhaAtual, String novaSenha) {
        Pessoa pessoa = buscarPorId(idPessoa);

        if (!bCryptPasswordEncoder.matches(senhaAtual, pessoa.getSenha())) {
            throw new RegraNegocioException("Senha atual incorreta.");
        }

        if (bCryptPasswordEncoder.matches(novaSenha, pessoa.getSenha())) {
            throw new RegraNegocioException("A nova senha deve ser diferente da atual.");
        }

        pessoa.setSenha(bCryptPasswordEncoder.encode(novaSenha));
        repo.save(pessoa);
    }
}
