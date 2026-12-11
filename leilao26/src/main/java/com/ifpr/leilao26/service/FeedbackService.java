package com.ifpr.leilao26.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.ifpr.leilao26.dto.FeedbackRequestDTO;
import com.ifpr.leilao26.model.Feedback;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.repository.FeedbackRepository;
import com.ifpr.leilao26.repository.PessoaRepository;

@Service
public class FeedbackService {
    @Autowired private FeedbackRepository repo;
    @Autowired private PessoaRepository pessoaRepo;

    public Feedback criarFeedback(FeedbackRequestDTO dados, Pessoa autor) {
        Feedback feedback = new Feedback();
        preencher(feedback, dados);
        feedback.setAutor(autor);
        feedback.setDataHora(LocalDateTime.now());
        return repo.save(feedback);
    }

    // Autor e data original não mudam na edição.
    public Feedback atualizarFeedback(Long id, FeedbackRequestDTO dados) {
        Feedback existente = repo.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Feedback não encontrado."));
        preencher(existente, dados);
        return repo.save(existente);
    }

    private void preencher(Feedback feedback, FeedbackRequestDTO dados) {
        Pessoa destinatario = pessoaRepo.findById(dados.getDestinatarioId())
            .orElseThrow(() -> new IllegalArgumentException("Pessoa avaliada não encontrada."));

        feedback.setDestinatario(destinatario);
        feedback.setNota(dados.getNota());
        feedback.setComentario(dados.getComentario());
    }

    public List<Feedback> buscarTodos(){
        return repo.findAll();
    }

    public Feedback buscarPorId(Long id){
        return repo.findById(id).orElse(null);
    }

    public void excluirFeedback(Long id){
        repo.deleteById(id);
    }
}
