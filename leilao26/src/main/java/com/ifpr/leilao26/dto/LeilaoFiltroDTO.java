package com.ifpr.leilao26.dto;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.ifpr.leilao26.enums.StatusLeilao;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class LeilaoFiltroDTO {

    @Size(max = 100, message = "O termo de busca deve ter no máximo 100 caracteres.")
    private String termo;

    private StatusLeilao status;

    private Long categoriaId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataInicio;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dataFim;

    @AssertTrue(message = "A data final do filtro não pode ser anterior à data inicial.")
    public boolean isIntervaloValido() {
        return dataInicio == null || dataFim == null || !dataFim.isBefore(dataInicio);
    }
}
