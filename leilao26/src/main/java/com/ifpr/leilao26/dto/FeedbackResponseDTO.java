package com.ifpr.leilao26.dto;

import java.time.LocalDateTime;

import com.ifpr.leilao26.model.Feedback;

import lombok.Data;

// Devolve só id e username de autor/destinatário, nunca a entidade Pessoa inteira.
@Data
public class FeedbackResponseDTO {
    private Long id;
    private Integer nota;
    private String comentario;
    private LocalDateTime dataHora;
    private Long autorId;
    private String autorUsername;
    private Long destinatarioId;
    private String destinatarioUsername;

    public static FeedbackResponseDTO from(Feedback feedback) {
        FeedbackResponseDTO dto = new FeedbackResponseDTO();
        dto.id = feedback.getId();
        dto.nota = feedback.getNota();
        dto.comentario = feedback.getComentario();
        dto.dataHora = feedback.getDataHora();
        if (feedback.getAutor() != null) {
            dto.autorId = feedback.getAutor().getId();
            dto.autorUsername = feedback.getAutor().getUsername();
        }
        if (feedback.getDestinatario() != null) {
            dto.destinatarioId = feedback.getDestinatario().getId();
            dto.destinatarioUsername = feedback.getDestinatario().getUsername();
        }
        return dto;
    }
}
