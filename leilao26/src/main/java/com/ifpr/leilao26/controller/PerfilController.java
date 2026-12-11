package com.ifpr.leilao26.controller;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.leilao26.dto.PerfilRequestDTO;
import com.ifpr.leilao26.dto.PerfilResponseDTO;
import com.ifpr.leilao26.model.Perfil;
import com.ifpr.leilao26.service.PerfilService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/perfil")
@CrossOrigin
@PreAuthorize("hasRole('ADMIN')")
public class PerfilController {

    @Autowired
    private PerfilService serv;

    @GetMapping("/buscar")
    public List<PerfilResponseDTO> buscarTodos() {
        return serv.buscarTodos().stream().map(this::paraDTO).toList();
    }

    @GetMapping("/buscar/id/{id}")
    public PerfilResponseDTO buscarPorId(@PathVariable Long id) {
        return paraDTO(serv.buscarPorId(id));
    }

    @PostMapping("/registrar")
    public ResponseEntity<PerfilResponseDTO> criarPerfil(@Valid @RequestBody PerfilRequestDTO dados) {
        return ResponseEntity.status(HttpStatus.CREATED).body(paraDTO(serv.criarPerfil(dados)));
    }

    @PutMapping("/atualizar/{id}")
    public PerfilResponseDTO atualizarPerfil(@PathVariable Long id, @Valid @RequestBody PerfilRequestDTO dados) {
        return paraDTO(serv.atualizarPerfil(id, dados));
    }

    @DeleteMapping("/excluir/{id}")
    public ResponseEntity<Void> excluirPerfil(@PathVariable Long id) {
        serv.excluirPerfil(id);
        return ResponseEntity.noContent().build();
    }

    private PerfilResponseDTO paraDTO(Perfil perfil) {
        return PerfilResponseDTO.from(perfil, serv.contarPessoas(perfil.getId()));
    }
}
