package com.ifpr.leilao26.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.ifpr.leilao26.dto.FeedbackRequestDTO;
import com.ifpr.leilao26.dto.FeedbackResponseDTO;
import com.ifpr.leilao26.model.Feedback;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.service.FeedbackService;

import jakarta.validation.Valid;

@RestController
@CrossOrigin
@RequestMapping("/feedback")
public class FeedbackController {
    @Autowired private FeedbackService serv;

    @PostMapping("/registrar")
    public ResponseEntity<?> criarFeedback(@Valid @RequestBody FeedbackRequestDTO dados,
                                           @AuthenticationPrincipal Pessoa pessoaLogada){
        try {
            Feedback criado = serv.criarFeedback(dados, pessoaLogada);
            return ResponseEntity.status(HttpStatus.CREATED).body(FeedbackResponseDTO.from(criado));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PutMapping("/atualizar/{id}")
    public ResponseEntity<?> atualizarFeedback(@Valid @RequestBody FeedbackRequestDTO dados,
                                               @PathVariable("id") Long id){
        if (serv.buscarPorId(id) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Feedback não encontrado.");
        }
        try {
            return ResponseEntity.ok(FeedbackResponseDTO.from(serv.atualizarFeedback(id, dados)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/buscar")
    public List<FeedbackResponseDTO> buscarTodos(){
        return serv.buscarTodos().stream().map(FeedbackResponseDTO::from).toList();
    }

    @GetMapping("/buscar/id/{id}")
    public FeedbackResponseDTO buscarPorId(@PathVariable("id") Long id){
        Feedback feedback = serv.buscarPorId(id);
        if (feedback == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Feedback não encontrado.");
        }
        return FeedbackResponseDTO.from(feedback);
    }

    @DeleteMapping("/excluir/{id}")
    public void excluirFeedback(@PathVariable("id") Long id){
        serv.excluirFeedback(id);
    }
}
