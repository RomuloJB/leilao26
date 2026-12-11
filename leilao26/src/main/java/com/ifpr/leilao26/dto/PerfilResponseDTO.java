package com.ifpr.leilao26.dto;

import com.ifpr.leilao26.enums.TipoPerfil;
import com.ifpr.leilao26.model.Perfil;

import lombok.Data;

@Data
public class PerfilResponseDTO {
    private Long id;
    private TipoPerfil tipo;
    private long totalPessoas;

    public static PerfilResponseDTO from(Perfil perfil, long totalPessoas) {
        PerfilResponseDTO dto = new PerfilResponseDTO();
        dto.id = perfil.getId();
        dto.tipo = perfil.getTipo();
        dto.totalPessoas = totalPessoas;
        return dto;
    }
}
