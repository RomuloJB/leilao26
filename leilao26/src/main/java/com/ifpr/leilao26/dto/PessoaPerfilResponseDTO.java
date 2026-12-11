package com.ifpr.leilao26.dto;

import com.ifpr.leilao26.enums.TipoPerfil;
import com.ifpr.leilao26.model.PessoaPerfil;

import lombok.Data;

@Data
public class PessoaPerfilResponseDTO {
    private Long id;
    private Long pessoaId;
    private String pessoaUsername;
    private Long perfilId;
    private TipoPerfil tipo;

    public static PessoaPerfilResponseDTO from(PessoaPerfil vinculo) {
        PessoaPerfilResponseDTO dto = new PessoaPerfilResponseDTO();
        dto.id = vinculo.getId();
        if (vinculo.getPessoa() != null) {
            dto.pessoaId = vinculo.getPessoa().getId();
            dto.pessoaUsername = vinculo.getPessoa().getUsername();
        }
        if (vinculo.getPerfil() != null) {
            dto.perfilId = vinculo.getPerfil().getId();
            dto.tipo = vinculo.getPerfil().getTipo();
        }
        return dto;
    }
}
