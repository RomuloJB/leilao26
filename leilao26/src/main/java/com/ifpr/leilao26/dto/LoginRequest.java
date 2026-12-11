package com.ifpr.leilao26.dto;

import jakarta.validation.constraints.NotBlank;

// No login só se exige que os campos venham preenchidos: as regras de formato de
// usuário e senha valem para o cadastro, e contas antigas podem não segui-las.
public class LoginRequest {
    @NotBlank(message = "Informe o usuário.")
    private String username;

    @NotBlank(message = "Informe a senha.")
    private String senha;

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getSenha() { return senha; }
    public void setSenha(String senha) { this.senha = senha; }
}
