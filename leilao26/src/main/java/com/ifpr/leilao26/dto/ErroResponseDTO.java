package com.ifpr.leilao26.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErroResponseDTO(
    LocalDateTime timestamp,
    int status,
    String codigo,
    String message,
    String path,
    List<CampoErroDTO> campos
) {
    public static ErroResponseDTO de(int status, String codigo, String message, String path,
                                     List<CampoErroDTO> campos) {
        return new ErroResponseDTO(LocalDateTime.now(), status, codigo, message, path, campos);
    }
}
