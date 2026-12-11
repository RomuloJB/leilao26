package com.ifpr.leilao26.dto;

import java.time.LocalDateTime;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;

// Corpo das respostas de erro de entrada (validação, JSON mal formatado, parâmetro inválido).
// "message" é o campo que o front já lê (error.response.data.message);
// "erros" traz a mensagem de cada campo inválido, quando houver.
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ErroResponseDTO(
    LocalDateTime timestamp,
    int status,
    String message,
    String path,
    Map<String, String> erros
) {}
