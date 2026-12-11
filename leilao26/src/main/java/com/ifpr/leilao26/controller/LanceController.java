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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.leilao26.dto.LanceRequestDTO;
import com.ifpr.leilao26.dto.LanceResponseDTO;
import com.ifpr.leilao26.model.Lance;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.service.LanceService;

import jakarta.validation.Valid;

@RestController
@CrossOrigin
@RequestMapping("/lance")
public class LanceController {
    @Autowired private LanceService serv;

    @PostMapping("/registrar")
    public ResponseEntity<LanceResponseDTO> registrarLance(@Valid @RequestBody LanceRequestDTO request,
                                                           @AuthenticationPrincipal Pessoa pessoaLogada) {
        Lance criado = serv.registrarLance(request.getLeilaoId(), request.getValorLance(), pessoaLogada);
        return ResponseEntity.status(HttpStatus.CREATED).body(LanceResponseDTO.from(criado));
    }

    @GetMapping("/buscar/leilao/{leilaoId}")
    public List<LanceResponseDTO> buscarPorLeilao(@PathVariable Long leilaoId) {
        return serv.buscarPorLeilao(leilaoId).stream().map(LanceResponseDTO::from).toList();
    }

    @GetMapping("/buscar/leilao/{leilaoId}/recentes")
    public List<LanceResponseDTO> buscarRecentesPorLeilao(@PathVariable Long leilaoId) {
        return serv.buscarRecentesPorLeilao(leilaoId).stream().map(LanceResponseDTO::from).toList();
    }

    @GetMapping("/buscar")
    public List<LanceResponseDTO> buscarTodos(){
        return serv.buscarTodos().stream().map(LanceResponseDTO::from).toList();
    }

    @GetMapping("/buscar/id/{id}")
    public LanceResponseDTO buscarPorId(@PathVariable Long id){
        return LanceResponseDTO.from(serv.buscarPorId(id));
    }

    @DeleteMapping("/excluir/{id}")
    public ResponseEntity<Void> excluirLance(@PathVariable Long id){
        serv.excluirLance(id);
        return ResponseEntity.noContent().build();
    }
}
