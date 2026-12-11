package com.ifpr.leilao26.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

@Data
public class PagamentoRequestDTO {

    @NotNull(message = "Informe o valor do pagamento.")
    @Positive(message = "O valor do pagamento deve ser maior que zero.")
    private Float valor;
}
