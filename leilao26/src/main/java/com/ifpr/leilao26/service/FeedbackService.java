package com.ifpr.leilao26.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import com.ifpr.leilao26.dto.FeedbackRequestDTO;
import com.ifpr.leilao26.enums.TipoPerfil;
import com.ifpr.leilao26.exception.RecursoNaoEncontradoException;
import com.ifpr.leilao26.exception.RegraNegocioException;
import com.ifpr.leilao26.model.Feedback;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.repository.FeedbackRepository;
import com.ifpr.leilao26.repository.PessoaRepository;

@Service
public class FeedbackService {
    @Autowired private FeedbackRepository repo;
    @Autowired private PessoaRepository pessoaRepo;

    public Feedback criarFeedback(FeedbackRequestDTO dados, Pessoa autor) {
        impedirAutoavaliacao(dados, autor);

        Feedback feedback = new Feedback();
        preencher(feedback, dados);
        feedback.setAutor(autor);
        feedback.setDataHora(LocalDateTime.now());
        return repo.save(feedback);
    }

    public Feedback atualizarFeedback(Long id, FeedbackRequestDTO dados, Pessoa solicitante) {
        Feedback existente = buscarPorId(id);
        verificarAutoria(existente, solicitante);
        impedirAutoavaliacao(dados, existente.getAutor());

        preencher(existente, dados);
        return repo.save(existente);
    }

    private void preencher(Feedback feedback, FeedbackRequestDTO dados) {
        Pessoa destinatario = pessoaRepo.findById(dados.getDestinatarioId())
            .orElseThrow(() -> new RegraNegocioException("Pessoa avaliada não encontrada."));

        feedback.setDestinatario(destinatario);
        feedback.setNota(dados.getNota());
        feedback.setComentario(dados.getComentario());
    }

    public List<Feedback> buscarTodos(){
        return repo.findAll();
    }

    public Feedback buscarPorId(Long id){
        return repo.findById(id)
            .orElseThrow(() -> new RecursoNaoEncontradoException("Feedback não encontrado."));
    }

    public void excluirFeedback(Long id, Pessoa solicitante){
        Feedback feedback = buscarPorId(id);
        verificarAutoria(feedback, solicitante);
        repo.delete(feedback);
    }

    private void verificarAutoria(Feedback feedback, Pessoa solicitante) {
        boolean ehAutor = feedback.getAutor() != null
            && feedback.getAutor().getId().equals(solicitante.getId());

        if (!ehAutor && !solicitante.possuiPerfil(TipoPerfil.ADMIN)) {
            throw new AccessDeniedException("Você só pode alterar os feedbacks que você escreveu.");
        }
    }

    private void impedirAutoavaliacao(FeedbackRequestDTO dados, Pessoa autor) {
        if (autor != null && dados.getDestinatarioId().equals(autor.getId())) {
            throw new RegraNegocioException("Você não pode avaliar a si mesmo.");
        }
    }
}
