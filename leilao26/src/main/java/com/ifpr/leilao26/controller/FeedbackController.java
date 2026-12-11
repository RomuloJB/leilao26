package com.ifpr.leilao26.controller;

import java.util.List;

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
    public ResponseEntity<FeedbackResponseDTO> criarFeedback(@Valid @RequestBody FeedbackRequestDTO dados,
                                                             @AuthenticationPrincipal Pessoa pessoaLogada){
        Feedback criado = serv.criarFeedback(dados, pessoaLogada);
        return ResponseEntity.status(HttpStatus.CREATED).body(FeedbackResponseDTO.from(criado));
    }

    @PutMapping("/atualizar/{id}")
    public FeedbackResponseDTO atualizarFeedback(@Valid @RequestBody FeedbackRequestDTO dados,
                                                 @PathVariable("id") Long id,
                                                 @AuthenticationPrincipal Pessoa pessoaLogada){
        return FeedbackResponseDTO.from(serv.atualizarFeedback(id, dados, pessoaLogada));
    }

    @GetMapping("/buscar")
    public List<FeedbackResponseDTO> buscarTodos(){
        return serv.buscarTodos().stream().map(FeedbackResponseDTO::from).toList();
    }

    @GetMapping("/buscar/id/{id}")
    public FeedbackResponseDTO buscarPorId(@PathVariable("id") Long id){
        return FeedbackResponseDTO.from(serv.buscarPorId(id));
    }

    @DeleteMapping("/excluir/{id}")
    public ResponseEntity<Void> excluirFeedback(@PathVariable("id") Long id,
                                                @AuthenticationPrincipal Pessoa pessoaLogada){
        serv.excluirFeedback(id, pessoaLogada);
        return ResponseEntity.noContent().build();
    }
}
