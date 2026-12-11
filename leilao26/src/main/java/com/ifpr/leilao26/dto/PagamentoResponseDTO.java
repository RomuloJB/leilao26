package com.ifpr.leilao26.dto;

import java.time.LocalDateTime;

import com.ifpr.leilao26.model.Pagamento;

import lombok.Data;

// Devolve só id e username de quem pagou, nunca a entidade Pessoa inteira.
@Data
public class PagamentoResponseDTO {
    private Long id;
    private Float valor;
    private LocalDateTime dataHora;
    private String status;
    private Long pessoaId;
    private String pessoaUsername;

    public static PagamentoResponseDTO from(Pagamento pagamento) {
        PagamentoResponseDTO dto = new PagamentoResponseDTO();
        dto.id = pagamento.getId();
        dto.valor = pagamento.getValor();
        dto.dataHora = pagamento.getDataHora();
        dto.status = pagamento.getStatus();
        if (pagamento.getPessoa() != null) {
            dto.pessoaId = pagamento.getPessoa().getId();
            dto.pessoaUsername = pagamento.getPessoa().getUsername();
        }
        return dto;
    }
}
