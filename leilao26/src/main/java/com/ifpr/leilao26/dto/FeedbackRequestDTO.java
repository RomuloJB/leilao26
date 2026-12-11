package com.ifpr.leilao26.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

// Corpo do POST /feedback/registrar e do PUT /feedback/atualizar/{id}.
// O autor não vem aqui: é sempre o usuário logado (vem do token).
@Data
public class FeedbackRequestDTO {

    @NotNull(message = "Informe quem está sendo avaliado.")
    private Long destinatarioId;

    @NotNull(message = "Informe a nota.")
    @Min(value = 1, message = "A nota deve ser no mínimo 1.")
    @Max(value = 5, message = "A nota deve ser no máximo 5.")
    private Integer nota;

    @Size(max = 255, message = "O comentário deve ter no máximo 255 caracteres.")
    private String comentario;
}
