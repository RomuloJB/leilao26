package com.ifpr.leilao26.controller;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.ifpr.leilao26.dto.LeilaoFiltroDTO;
import com.ifpr.leilao26.dto.LeilaoRequestDTO;
import com.ifpr.leilao26.dto.LeilaoResponseDTO;
import com.ifpr.leilao26.enums.StatusLeilao;
import com.ifpr.leilao26.enums.TipoPerfil;
import com.ifpr.leilao26.model.Leilao;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.service.LeilaoService;

import jakarta.validation.Valid;

@RestController
@CrossOrigin
@RequestMapping("/leilao")
public class LeilaoController {
    @Autowired private LeilaoService serv;

    @PostMapping("/registrar")
    public ResponseEntity<?> criarLeilao(@Valid @RequestBody LeilaoRequestDTO dados,
                                         @AuthenticationPrincipal Pessoa pessoaLogada) {
        try {
            Leilao criado = serv.criarLeilao(dados, pessoaLogada);
            return ResponseEntity.status(HttpStatus.CREATED).body(LeilaoResponseDTO.from(criado));
        } catch (IllegalArgumentException e) {
            // ex.: categoria inexistente. Mesmo formato do LanceController (e.response.data.message).
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @PutMapping("/atualizar/{id}")
    public ResponseEntity<?> atualizarLeilao(@Valid @RequestBody LeilaoRequestDTO dados,
                                             @PathVariable("id") Long id,
                                             @AuthenticationPrincipal Pessoa pessoaLogada) {
        Leilao existente = serv.buscarPorId(id);
        if (existente == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Leilão não encontrado.");
        }
        verificarPermissao(existente, pessoaLogada);

        try {
            return ResponseEntity.ok(LeilaoResponseDTO.from(serv.atualizarLeilao(id, dados)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // Lista os leilões; os filtros são opcionais e se combinam (ver LeilaoFiltroDTO). Ex.:
    //   GET /leilao/buscar
    //   GET /leilao/buscar?status=ABERTO&categoriaId=1
    //   GET /leilao/buscar?termo=nelore&dataInicio=2026-12-01&dataFim=2026-12-31
    @GetMapping("/buscar")
    public List<LeilaoResponseDTO> buscar(@Valid @ModelAttribute LeilaoFiltroDTO filtro) {
        return paraDTO(serv.buscar(filtro));
    }

    @GetMapping("/buscar/id/{id}")
    public LeilaoResponseDTO buscarPorId(@PathVariable() Long id) {
        Leilao leilao = serv.buscarPorId(id);
        if (leilao == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Leilão não encontrado.");
        }
        return LeilaoResponseDTO.from(leilao);
    }

    // Parte do título, sem diferenciar maiúsculas/minúsculas
    @GetMapping("/buscar/titulo/{titulo}")
    public List<LeilaoResponseDTO> buscarPorTitulo(@PathVariable String titulo) {
        return paraDTO(serv.buscarPorTitulo(titulo));
    }

    // Data e hora exatas no formato ISO, ex.: /leilao/buscar/inicio/2026-12-10T14:30:00
    @GetMapping("/buscar/inicio/{dataHoraInicio}")
    public List<LeilaoResponseDTO> buscarPorDataHoraInicio(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dataHoraInicio) {
        return paraDTO(serv.buscarPorDataHoraInicio(dataHoraInicio));
    }

    @GetMapping("/buscar/fim/{dataHoraFim}")
    public List<LeilaoResponseDTO> buscarPorDataHoraFim(
            @PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dataHoraFim) {
        return paraDTO(serv.buscarPorDataHoraFim(dataHoraFim));
    }

    @GetMapping("/buscar/status/{status}")
    public List<LeilaoResponseDTO> buscarPorStatus(@PathVariable StatusLeilao status) {
        return paraDTO(serv.buscarPorStatusLeilao(status));
    }

    @GetMapping("/buscar/incremento/{valorIncremento}")
    public List<LeilaoResponseDTO> buscarPorValorIncremento(@PathVariable Float valorIncremento) {
        return paraDTO(serv.buscarPorValorIncremento(valorIncremento));
    }

    @GetMapping("/buscar/lanceMinimo/{lanceMinimo}")
    public List<LeilaoResponseDTO> buscarPorLanceMinimo(@PathVariable Float lanceMinimo) {
        return paraDTO(serv.buscarPorLanceMinimo(lanceMinimo));
    }


    @DeleteMapping("/excluir/{id}")
    public ResponseEntity<?> excluirLeilao(@PathVariable Long id,
                                           @AuthenticationPrincipal Pessoa pessoaLogada) {
        Leilao existente = serv.buscarPorId(id);
        if (existente == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Leilão não encontrado.");
        }
        verificarPermissao(existente, pessoaLogada);

        try {
            serv.excluirLeilao(id);
        } catch (IllegalArgumentException e) {
            // Regra de status (só ENCERRADO/CANCELADO). Mesmo formato do LanceController,
            // pro front exibir e.response.data.message.
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
        return ResponseEntity.noContent().build();
    }

    private List<LeilaoResponseDTO> paraDTO(List<Leilao> leiloes) {
        return leiloes.stream().map(LeilaoResponseDTO::from).toList();
    }

    // Regra: ADMIN pode alterar qualquer leilão; os demais só os que eles mesmos criaram.
    // Não depende de ser COMPRADOR ou VENDEDOR: os dois perfis têm os mesmos direitos.
    private void verificarPermissao(Leilao leilao, Pessoa pessoaLogada) {
        boolean isAdmin = temPerfil(pessoaLogada, TipoPerfil.ADMIN);
        boolean isDono = leilao.getVendedor() != null
            && leilao.getVendedor().getId().equals(pessoaLogada.getId());

        if (!isAdmin && !isDono) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Você não tem permissão para alterar este leilão.");
        }
    }

    private boolean temPerfil(Pessoa pessoa, TipoPerfil tipo) {
        return pessoa.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_" + tipo.name()));
    }
}
