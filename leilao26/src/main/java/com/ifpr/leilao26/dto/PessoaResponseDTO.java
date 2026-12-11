package com.ifpr.leilao26.dto;

import java.util.List;

import com.ifpr.leilao26.model.Pessoa;

import lombok.Data;

// Nunca devolver a entidade Pessoa direto: ela carrega o código de recuperação de senha
// (codigoValidacao), a foto em bytes e listas que fazem ciclo no JSON (perfis -> pessoa -> perfis...).
@Data
public class PessoaResponseDTO {
    private Long id;
    private String username;
    private String email;
    private Boolean ativo;
    private List<String> perfis;

    public static PessoaResponseDTO from(Pessoa pessoa) {
        PessoaResponseDTO dto = new PessoaResponseDTO();
        dto.id = pessoa.getId();
        dto.username = pessoa.getUsername();
        dto.email = pessoa.getEmail();
        dto.ativo = pessoa.getAtivo();
        dto.perfis = pessoa.getAuthorities().stream()
            .map(a -> a.getAuthority().replace("ROLE_", ""))
            .toList();
        return dto;
    }
}
