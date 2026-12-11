package com.ifpr.leilao26.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.ifpr.leilao26.dto.PagamentoRequestDTO;
import com.ifpr.leilao26.exception.RecursoNaoEncontradoException;
import com.ifpr.leilao26.model.Pagamento;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.repository.PagamentoRepository;

@Service
public class PagamentoService {
    @Autowired private PagamentoRepository repo;

    public Pagamento criarPagamento(PagamentoRequestDTO dados, Pessoa pagador) {
        Pagamento pagamento = new Pagamento();
        pagamento.setValor(dados.getValor());
        pagamento.setStatus(dados.getStatus());
        pagamento.setPessoa(pagador);
        pagamento.setDataHora(LocalDateTime.now());
        return repo.save(pagamento);
    }

    public Pagamento atualizarPagamento(Long id, PagamentoRequestDTO dados){
        Pagamento existente = buscarPorId(id);
        existente.setValor(dados.getValor());
        existente.setStatus(dados.getStatus());
        return repo.save(existente);
    }

    public List<Pagamento> buscarTodos(){
        return repo.findAll();
    }

    public Pagamento buscarPorId(Long id){
        return repo.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Pagamento não encontrado."));
    }

    public List<Pagamento> buscarPorDataHora(LocalDateTime dataHora){
        return repo.findByDataHora(dataHora);
    }

    public List<Pagamento> buscarPorStatus(String status){
        return repo.findByStatus(status);
    }

    public void excluirPagamento(Long id){
        repo.delete(buscarPorId(id));
    }
}
