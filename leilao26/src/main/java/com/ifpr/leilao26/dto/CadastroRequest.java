package com.ifpr.leilao26.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// O perfil não vem mais no cadastro: todo novo usuário entra como COMPRADOR
// (atribuído no AuthController.registrar).
// As regras espelham as do front (utils/validacoes.js: validarUsername, validarEmail, validarNovaSenha).
public class CadastroRequest {
    @NotBlank(message = "Informe o nome de usuário.")
    @Size(min = 3, max = 30, message = "O usuário deve ter entre 3 e 30 caracteres.")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$",
             message = "Use apenas letras, números, ponto, hífen ou underline no usuário (sem espaços).")
    private String username;

    @NotBlank(message = "Informe o e-mail.")
    @Email(message = "E-mail inválido.")
    @Size(max = 255, message = "O e-mail deve ter no máximo 255 caracteres.")
    private String email;

    // Máximo de 72: o BCrypt não aceita senhas maiores que isso.
    @NotBlank(message = "Informe a senha.")
    @Size(min = 6, max = 72, message = "A senha deve ter entre 6 e 72 caracteres.")
    @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).*$", message = "A senha deve conter letras e números.")
    private String senha;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
}
