package com.ifpr.leilao26.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

// Corpo do POST /pagamento/registrar e do PUT /pagamento/atualizar/{id}.
// Quem paga não vem aqui: é sempre o usuário logado (vem do token).
@Data
public class PagamentoRequestDTO {

    @NotNull(message = "Informe o valor do pagamento.")
    @Positive(message = "O valor do pagamento deve ser maior que zero.")
    private Float valor;

    @NotBlank(message = "Informe o status do pagamento.")
    @Size(max = 30, message = "O status do pagamento deve ter no máximo 30 caracteres.")
    private String status;
}
