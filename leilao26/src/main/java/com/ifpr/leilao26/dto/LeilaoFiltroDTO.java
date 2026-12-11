package com.ifpr.leilao26.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.ifpr.leilao26.enums.StatusLeilao;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import lombok.Data;

// Filtros de GET /leilao/buscar, vindos da query string. Todos são opcionais:
// os que não vierem são ignorados e os demais se combinam (E). Ex.:
//   /leilao/buscar?termo=nelore&status=ABERTO&categoriaId=1&dataInicio=2026-12-01&dataFim=2026-12-31
@Data
public class LeilaoFiltroDTO {

    // Procura no título e na descrição, sem diferenciar maiúsculas de minúsculas.
    @Size(max = 100, message = "O termo de busca deve ter no máximo 100 caracteres.")
    private String termo;

    private StatusLeilao status;

    private Long categoriaId;

    // Leilões que começam a partir deste dia (formato yyyy-MM-dd).
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataInicio;

    // Leilões que terminam até este dia, inclusive (formato yyyy-MM-dd).
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataFim;

    @AssertTrue(message = "A data final do filtro não pode ser anterior à data inicial.")
    public boolean isIntervaloValido() {
        return dataInicio == null || dataFim == null || !dataFim.isBefore(dataInicio);
    }
}
