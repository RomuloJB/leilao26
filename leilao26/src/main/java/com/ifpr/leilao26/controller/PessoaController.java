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

import com.ifpr.leilao26.dto.CadastroRequest;
import com.ifpr.leilao26.dto.PessoaResponseDTO;
import com.ifpr.leilao26.dto.PessoaUpdateDTO;
import com.ifpr.leilao26.dto.TrocarSenhaRequest;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.service.PessoaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/pessoa")
@CrossOrigin
public class PessoaController {
    @Autowired private PessoaService serv;

    @GetMapping("/buscar")
    public List<PessoaResponseDTO> buscarTodos(){
        return serv.buscarTodos().stream().map(PessoaResponseDTO::from).toList();
    }

    @GetMapping("/buscar/id/{id}")
    public PessoaResponseDTO buscarPessoaPorId(@PathVariable Long id) {
        Pessoa pessoa = serv.buscarPessoaPorId(id);
        if (pessoa == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pessoa não encontrada.");
        }
        return PessoaResponseDTO.from(pessoa);
    }

    // Mesmas regras de usuário/e-mail/senha do cadastro público (/auth/registrar)
    @PostMapping("/registrar")
    public ResponseEntity<?> criarPessoa(@Valid @RequestBody CadastroRequest dados){
        Pessoa pessoa = new Pessoa();
        pessoa.setUsername(dados.getUsername());
        pessoa.setEmail(dados.getEmail());
        pessoa.setSenha(dados.getSenha());
        try {
            Pessoa criada = serv.criarPessoa(pessoa);
            return ResponseEntity.status(HttpStatus.CREATED).body(PessoaResponseDTO.from(criada));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PutMapping("/atualizar/{id}")
    public ResponseEntity<?> atualizarPessoa(@Valid @RequestBody PessoaUpdateDTO dados,
                                             @PathVariable("id") Long id) {
        if (serv.buscarPessoaPorId(id) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pessoa não encontrada.");
        }
        try {
            return ResponseEntity.ok(PessoaResponseDTO.from(serv.atualizarPessoa(id, dados)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @DeleteMapping("/excluir/{id}")
    public ResponseEntity<Void> excluirPessoa(@PathVariable Long id){
        serv.excluirPessoa(id);
        return ResponseEntity.noContent().build();
    }

    // Troca a senha do próprio usuário logado (o id vem do token, não do corpo da requisição)
    @PutMapping("/trocar-senha")
    public ResponseEntity<Map<String, String>> trocarSenha(@Valid @RequestBody TrocarSenhaRequest request,
                                                           @AuthenticationPrincipal Pessoa pessoaLogada) {
        try {
            serv.trocarSenha(pessoaLogada.getId(), request.getSenhaAtual(), request.getNovaSenha());
            return ResponseEntity.ok(Map.of("message", "Senha alterada com sucesso."));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}
