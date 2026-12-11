package com.ifpr.leilao26.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PessoaPerfilRequestDTO {

    @NotNull(message = "Informe a pessoa.")
    private Long pessoaId;

    @NotNull(message = "Informe o perfil.")
    private Long perfilId;
}
