package com.ifpr.leilao26.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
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
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.leilao26.dto.PagamentoAtualizacaoDTO;
import com.ifpr.leilao26.dto.PagamentoRequestDTO;
import com.ifpr.leilao26.dto.PagamentoResponseDTO;
import com.ifpr.leilao26.model.Pagamento;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.service.PagamentoService;

import jakarta.validation.Valid;

@RestController
@CrossOrigin
@RequestMapping("/pagamento")
public class PagamentoController {
    @Autowired private PagamentoService serv;

    @PostMapping("/registrar")
    public ResponseEntity<PagamentoResponseDTO> criarPagamento(@Valid @RequestBody PagamentoRequestDTO dados,
                                                               @AuthenticationPrincipal Pessoa pessoaLogada){
        Pagamento criado = serv.criarPagamento(dados, pessoaLogada);
        return ResponseEntity.status(HttpStatus.CREATED).body(PagamentoResponseDTO.from(criado));
    }

    @PutMapping("/atualizar/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public PagamentoResponseDTO atualizarPagamento(@Valid @RequestBody PagamentoAtualizacaoDTO dados,
                                                   @PathVariable("id") Long id){
        return PagamentoResponseDTO.from(serv.atualizarPagamento(id, dados));
    }

    @GetMapping("/buscar")
    public List<PagamentoResponseDTO> buscarTodos(@AuthenticationPrincipal Pessoa pessoaLogada){
        return paraDTO(serv.buscarTodos(pessoaLogada));
    }

    @GetMapping("/buscar/id/{id}")
    public PagamentoResponseDTO buscarPorId(@PathVariable("id") Long id,
                                            @AuthenticationPrincipal Pessoa pessoaLogada){
        return PagamentoResponseDTO.from(serv.buscarPorId(id, pessoaLogada));
    }

    @GetMapping("/buscar/data-hora/{dataHora}")
    public List<PagamentoResponseDTO> buscarPorDataHora(
            @PathVariable("dataHora") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dataHora,
            @AuthenticationPrincipal Pessoa pessoaLogada){
        return paraDTO(serv.buscarPorDataHora(dataHora, pessoaLogada));
    }

    @GetMapping("/buscar/status/{status}")
    public List<PagamentoResponseDTO> buscarPorStatus(@PathVariable("status") String status,
                                                      @AuthenticationPrincipal Pessoa pessoaLogada){
        return paraDTO(serv.buscarPorStatus(status, pessoaLogada));
    }

    @DeleteMapping("/excluir/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> excluirPagamento(@PathVariable("id") Long id){
        serv.excluirPagamento(id);
        return ResponseEntity.noContent().build();
    }

    private List<PagamentoResponseDTO> paraDTO(List<Pagamento> pagamentos) {
        return pagamentos.stream().map(PagamentoResponseDTO::from).toList();
    }
}
