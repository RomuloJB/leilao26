package com.ifpr.leilao26.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// Corpo do POST /lance/registrar. Quem dá o lance é sempre o usuário logado (vem do token),
// por isso não existe campo pessoaId aqui.
// As regras que dependem do leilão (mínimo, incremento, status) continuam no LanceService.
public class LanceRequestDTO {
    @NotNull(message = "Informe o leilão.")
    private Long leilaoId;

    @NotNull(message = "Informe o valor do lance.")
    @Positive(message = "O valor do lance deve ser maior que zero.")
    private Float valorLance;

    public Long getLeilaoId() { return leilaoId; }
    public void setLeilaoId(Long leilaoId) { this.leilaoId = leilaoId; }

    public Float getValorLance() { return valorLance; }
    public void setValorLance(Float valorLance) { this.valorLance = valorLance; }
}
