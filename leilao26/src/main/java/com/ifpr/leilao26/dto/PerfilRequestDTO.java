package com.ifpr.leilao26.dto;

import com.ifpr.leilao26.enums.TipoPerfil;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PerfilRequestDTO {

    @NotNull(message = "Informe o tipo do perfil.")
    private TipoPerfil tipo;
}
