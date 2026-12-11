package com.ifpr.leilao26.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

// Corpo do POST /categoria/registrar e do PUT /categoria/atualizar/{id}.
// Quem criou a categoria não vem aqui: é o ADMIN logado (vem do token).
@Data
public class CategoriaRequestDTO {

    @NotBlank(message = "Informe o nome da categoria.")
    @Size(max = 100, message = "O nome da categoria deve ter no máximo 100 caracteres.")
    private String nome;

    @Size(max = 255, message = "A descrição da categoria deve ter no máximo 255 caracteres.")
    private String observacao;

    // Emoji; alguns ocupam mais de um caractere em Java (ex.: 🐄 tem tamanho 2)
    @Size(max = 10, message = "O ícone deve ter no máximo 10 caracteres.")
    private String icone;
}
