package com.ifpr.leilao26.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.ifpr.leilao26.dto.PagamentoAtualizacaoDTO;
import com.ifpr.leilao26.dto.PagamentoRequestDTO;
import com.ifpr.leilao26.enums.TipoPerfil;
import com.ifpr.leilao26.exception.RecursoNaoEncontradoException;
import com.ifpr.leilao26.model.Pagamento;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.repository.PagamentoRepository;

@Service
public class PagamentoService {
    public static final String STATUS_INICIAL = "PENDENTE";

    @Autowired private PagamentoRepository repo;

    public Pagamento criarPagamento(PagamentoRequestDTO dados, Pessoa pagador) {
        Pagamento pagamento = new Pagamento();
        pagamento.setValor(dados.getValor());
        pagamento.setStatus(STATUS_INICIAL);
        pagamento.setPessoa(pagador);
        pagamento.setDataHora(LocalDateTime.now());
        return repo.save(pagamento);
    }

    public Pagamento atualizarPagamento(Long id, PagamentoAtualizacaoDTO dados){
        Pagamento existente = buscarExistente(id);
        existente.setValor(dados.getValor());
        existente.setStatus(dados.getStatus());
        return repo.save(existente);
    }

    public List<Pagamento> buscarTodos(Pessoa solicitante){
        if (ehAdmin(solicitante)) {
            return repo.findAll();
        }
        return repo.findByPessoaId(solicitante.getId());
    }

    public Pagamento buscarPorId(Long id, Pessoa solicitante){
        Pagamento pagamento = buscarExistente(id);
        boolean ehDono = pagamento.getPessoa() != null
            && pagamento.getPessoa().getId().equals(solicitante.getId());

        if (!ehDono && !ehAdmin(solicitante)) {
            throw new AccessDeniedException("Você não tem permissão para acessar este pagamento.");
        }
        return pagamento;
    }

    public List<Pagamento> buscarPorDataHora(LocalDateTime dataHora, Pessoa solicitante){
        if (ehAdmin(solicitante)) {
            return repo.findByDataHora(dataHora);
        }
        return repo.findByPessoaIdAndDataHora(solicitante.getId(), dataHora);
    }

    public List<Pagamento> buscarPorStatus(String status, Pessoa solicitante){
        if (ehAdmin(solicitante)) {
            return repo.findByStatus(status);
        }
        return repo.findByPessoaIdAndStatus(solicitante.getId(), status);
    }

    public void excluirPagamento(Long id){
        repo.delete(buscarExistente(id));
    }

    private Pagamento buscarExistente(Long id) {
        return repo.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Pagamento não encontrado."));
    }

    private boolean ehAdmin(Pessoa pessoa) {
        return pessoa.possuiPerfil(TipoPerfil.ADMIN);
    }
}
