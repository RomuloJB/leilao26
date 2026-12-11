package com.ifpr.leilao26.dto;

import java.time.LocalDateTime;

import com.ifpr.leilao26.enums.StatusLeilao;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

// Corpo do POST /leilao/registrar e do PUT /leilao/atualizar/{id}.
// O vendedor não vem aqui: é sempre o usuário logado (vem do token).
// As regras espelham as do formulário NovoLeilao.jsx.
@Data
public class LeilaoRequestDTO {

    @NotBlank(message = "Informe o título do leilão.")
    @Size(min = 3, max = 100, message = "O título deve ter entre 3 e 100 caracteres.")
    private String titulo;

    @NotBlank(message = "Informe uma descrição.")
    @Size(min = 10, max = 255, message = "A descrição deve ter entre 10 e 255 caracteres.")
    private String descricao;

    @Size(max = 255, message = "A descrição detalhada deve ter no máximo 255 caracteres.")
    private String descricaoDetalhada;

    @NotNull(message = "Informe a data e hora de início.")
    private LocalDateTime dataHoraInicio;

    @NotNull(message = "Informe a data e hora de encerramento.")
    private LocalDateTime dataHoraFim;

    // Opcional: no cadastro, se não vier, o leilão nasce ABERTO; na edição, mantém o atual.
    private StatusLeilao status;

    @Size(max = 255, message = "A observação deve ter no máximo 255 caracteres.")
    private String observacao;

    @NotNull(message = "Informe o incremento mínimo.")
    @Positive(message = "O incremento mínimo deve ser maior que zero.")
    private Float valorIncremento;

    @NotNull(message = "Informe o lance mínimo.")
    @Positive(message = "O lance mínimo deve ser maior que zero.")
    private Float lanceMinimo;

    @NotNull(message = "Selecione uma categoria.")
    private Long categoriaId;

    @AssertTrue(message = "O encerramento deve ser depois do início.")
    public boolean isPeriodoValido() {
        return dataHoraInicio == null || dataHoraFim == null || dataHoraFim.isAfter(dataHoraInicio);
    }
}
