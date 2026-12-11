package com.ifpr.leilao26.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

// Corpo do PUT /pessoa/atualizar/{id}. A senha não é alterada por aqui:
// ela tem fluxo próprio (/pessoa/trocar-senha e /auth/alterar-senha), que faz o BCrypt.
@Data
public class PessoaUpdateDTO {

    @NotBlank(message = "Informe o nome de usuário.")
    @Size(min = 3, max = 30, message = "O usuário deve ter entre 3 e 30 caracteres.")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$",
             message = "Use apenas letras, números, ponto, hífen ou underline no usuário (sem espaços).")
    private String username;

    @NotBlank(message = "Informe o e-mail.")
    @Email(message = "E-mail inválido.")
    @Size(max = 255, message = "O e-mail deve ter no máximo 255 caracteres.")
    private String email;
}
