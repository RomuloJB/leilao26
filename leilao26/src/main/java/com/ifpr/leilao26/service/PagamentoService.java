package com.ifpr.leilao26.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.ifpr.leilao26.dto.PagamentoRequestDTO;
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

    // Quem pagou e a data do registro não mudam na edição.
    public Pagamento atualizarPagamento(Long id, PagamentoRequestDTO dados){
        Pagamento existente = repo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Pagamento não encontrado."));
        existente.setValor(dados.getValor());
        existente.setStatus(dados.getStatus());
        return repo.save(existente);
    }

    public List<Pagamento> buscarTodos(){
        return repo.findAll();
    }

    public Pagamento buscarPorId(Long id){
        return repo.findById(id).orElse(null);
    }

    public List<Pagamento> buscarPorDataHora(LocalDateTime dataHora){
        return repo.findByDataHora(dataHora);
    }

    public List<Pagamento> buscarPorStatus(String status){
        return repo.findByStatus(status);
    }

    public void excluirPagamento(Long id){
        repo.deleteById(id);
    }
}
