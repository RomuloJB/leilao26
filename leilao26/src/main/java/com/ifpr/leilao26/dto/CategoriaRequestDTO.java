package com.ifpr.leilao26.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategoriaRequestDTO {

    @NotBlank(message = "Informe o nome da categoria.")
    @Size(max = 100, message = "O nome da categoria deve ter no máximo 100 caracteres.")
    private String nome;

    @Size(max = 255, message = "A descrição da categoria deve ter no máximo 255 caracteres.")
    private String observacao;

    @Size(max = 10, message = "O ícone deve ter no máximo 10 caracteres.")
    private String icone;
}
