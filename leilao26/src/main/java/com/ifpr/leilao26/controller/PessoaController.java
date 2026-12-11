package com.ifpr.leilao26.controller;

import java.util.List;
import java.util.Map;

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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.leilao26.dto.CadastroRequest;
import com.ifpr.leilao26.dto.PessoaResponseDTO;
import com.ifpr.leilao26.dto.PessoaUpdateDTO;
import com.ifpr.leilao26.dto.TrocarSenhaRequest;
import com.ifpr.leilao26.exception.RegraNegocioException;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.service.PessoaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/pessoa")
@CrossOrigin
public class PessoaController {
    @Autowired private PessoaService serv;

    @GetMapping("/buscar")
    @PreAuthorize("hasRole('ADMIN')")
    public List<PessoaResponseDTO> buscar(@RequestParam(required = false) String termo){
        return serv.buscar(termo).stream().map(PessoaResponseDTO::from).toList();
    }

    @GetMapping("/buscar/id/{id}")
    @PreAuthorize("isAuthenticated() and (hasRole('ADMIN') or #id == principal.id)")
    public PessoaResponseDTO buscarPorId(@PathVariable Long id) {
        return PessoaResponseDTO.from(serv.buscarPorId(id));
    }

    @PostMapping("/registrar")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PessoaResponseDTO> criarPessoa(@Valid @RequestBody CadastroRequest dados){
        Pessoa criada = serv.cadastrar(dados.getUsername(), dados.getEmail(), dados.getSenha());
        return ResponseEntity.status(HttpStatus.CREATED).body(PessoaResponseDTO.from(criada));
    }

    @PutMapping("/atualizar/{id}")
    @PreAuthorize("isAuthenticated() and (hasRole('ADMIN') or #id == principal.id)")
    public PessoaResponseDTO atualizarPessoa(@PathVariable("id") Long id,
                                             @Valid @RequestBody PessoaUpdateDTO dados) {
        return PessoaResponseDTO.from(serv.atualizarPessoa(id, dados));
    }

    @DeleteMapping("/excluir/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> excluirPessoa(@PathVariable Long id,
                                              @AuthenticationPrincipal Pessoa pessoaLogada){
        if (id.equals(pessoaLogada.getId())) {
            throw new RegraNegocioException("Você não pode excluir a sua própria conta.");
        }
        serv.excluirPessoa(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/trocar-senha")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Map<String, String>> trocarSenha(@Valid @RequestBody TrocarSenhaRequest request,
                                                           @AuthenticationPrincipal Pessoa pessoaLogada) {
        serv.trocarSenha(pessoaLogada.getId(), request.getSenhaAtual(), request.getNovaSenha());
        return ResponseEntity.ok(Map.of("message", "Senha alterada com sucesso."));
    }
}
