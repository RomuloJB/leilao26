package com.ifpr.leilao26.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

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
