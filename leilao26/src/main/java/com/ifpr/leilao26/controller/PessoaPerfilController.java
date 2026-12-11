package com.ifpr.leilao26.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.leilao26.dto.PessoaPerfilRequestDTO;
import com.ifpr.leilao26.dto.PessoaPerfilResponseDTO;
import com.ifpr.leilao26.model.PessoaPerfil;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.service.PessoaPerfilService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/pessoa-perfil")
@CrossOrigin
@PreAuthorize("hasRole('ADMIN')")
public class PessoaPerfilController {

    @Autowired
    private PessoaPerfilService serv;

    @GetMapping("/buscar/pessoa/{pessoaId}")
    public List<PessoaPerfilResponseDTO> buscarPorPessoa(@PathVariable Long pessoaId) {
        return serv.buscarPorPessoa(pessoaId).stream().map(PessoaPerfilResponseDTO::from).toList();
    }

    @GetMapping("/buscar/perfil/{perfilId}")
    public List<PessoaPerfilResponseDTO> buscarPorPerfil(@PathVariable Long perfilId) {
        return serv.buscarPorPerfil(perfilId).stream().map(PessoaPerfilResponseDTO::from).toList();
    }

    @PostMapping("/atribuir")
    public ResponseEntity<PessoaPerfilResponseDTO> atribuirPerfil(@Valid @RequestBody PessoaPerfilRequestDTO dados) {
        PessoaPerfil novo = serv.atribuirPerfil(dados.getPessoaId(), dados.getPerfilId());
        return ResponseEntity.status(HttpStatus.CREATED).body(PessoaPerfilResponseDTO.from(novo));
    }

    @DeleteMapping("/remover/{id}")
    public ResponseEntity<Void> removerPerfil(@PathVariable Long id,
                                              @AuthenticationPrincipal Pessoa pessoaLogada) {
        serv.removerPerfil(id, pessoaLogada);
        return ResponseEntity.noContent().build();
    }
}
