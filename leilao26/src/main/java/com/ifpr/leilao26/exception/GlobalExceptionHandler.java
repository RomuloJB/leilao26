package com.ifpr.leilao26.exception;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.ifpr.leilao26.dto.ErroResponseDTO;

import jakarta.servlet.http.HttpServletRequest;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;

// Por enquanto trata só os erros de ENTRADA (Bean Validation dos DTOs, JSON inválido e
// parâmetros de URL com tipo errado), sempre no formato do ErroResponseDTO.
//
// Sem este handler, o Spring responderia 400 encaminhando para /error, e como o
// SecurityConfig não libera /error, o cliente acabaria recebendo 403 sem mensagem.
@RestControllerAdvice
public class GlobalExceptionHandler {

    // @Valid falhou em um @RequestBody (DTO de entrada) ou @ModelAttribute (filtros da busca)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponseDTO> tratarValidacao(MethodArgumentNotValidException ex,
                                                           HttpServletRequest request) {
        Map<String, String> erros = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().stream()
            .sorted(Comparator.comparing(FieldError::getField))
            .forEach(erro -> erros.putIfAbsent(erro.getField(), mensagemDoCampo(erro)));

        String mensagem = erros.isEmpty()
            ? "Dados inválidos."
            : String.join(" ", erros.values());
        return resposta(HttpStatus.BAD_REQUEST, mensagem, request, erros);
    }

    // JSON mal formatado ou com valor do tipo errado (ex.: "status": "XYZ", data inválida)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponseDTO> tratarCorpoInvalido(HttpMessageNotReadableException ex,
                                                               HttpServletRequest request) {
        JacksonException erroJackson = encontrarErroJackson(ex);
        String campo = erroJackson != null ? caminhoDoCampo(erroJackson) : null;

        if (campo == null) {
            return resposta(HttpStatus.BAD_REQUEST,
                "Corpo da requisição inválido ou mal formatado.", request, null);
        }

        Class<?> tipo = erroJackson instanceof MismatchedInputException m ? m.getTargetType() : null;
        String mensagem = "Valor inválido para o campo '" + campo + "'." + valoresAceitos(tipo);
        return resposta(HttpStatus.BAD_REQUEST, mensagem, request, Map.of(campo, mensagem));
    }

    // Parâmetro da URL com tipo errado (ex.: /leilao/buscar/status/XYZ, /leilao/buscar/id/abc)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponseDTO> tratarParametroInvalido(MethodArgumentTypeMismatchException ex,
                                                                   HttpServletRequest request) {
        String mensagem = "Valor inválido para o parâmetro '" + ex.getName() + "': " + ex.getValue() + "."
            + valoresAceitos(ex.getRequiredType());
        return resposta(HttpStatus.BAD_REQUEST, mensagem, request, Map.of(ex.getName(), mensagem));
    }

    private String mensagemDoCampo(FieldError erro) {
        // Falha de conversão (ex.: ?status=XYZ ou ?dataInicio=abc nos filtros):
        // a mensagem padrão do Spring é técnica demais pra mostrar ao usuário.
        if (erro.isBindingFailure()) {
            Class<?> tipo = erro.contains(TypeMismatchException.class)
                ? erro.unwrap(TypeMismatchException.class).getRequiredType()
                : null;
            return "Valor inválido para o campo '" + erro.getField() + "'." + valoresAceitos(tipo);
        }
        return erro.getDefaultMessage();
    }

    private JacksonException encontrarErroJackson(Throwable ex) {
        for (Throwable causa = ex.getCause(); causa != null; causa = causa.getCause()) {
            if (causa instanceof JacksonException jackson) {
                return jackson;
            }
        }
        return null;
    }

    // Monta o caminho do campo no JSON, ex.: "status" ou "categoria.id"
    private String caminhoDoCampo(JacksonException ex) {
        String caminho = ex.getPath().stream()
            .map(JacksonException.Reference::getPropertyName)
            .filter(Objects::nonNull)
            .collect(Collectors.joining("."));
        return caminho.isEmpty() ? null : caminho;
    }

    private String valoresAceitos(Class<?> tipo) {
        if (tipo == null || !tipo.isEnum()) {
            return "";
        }
        return " Valores aceitos: " + Arrays.stream(tipo.getEnumConstants())
            .map(Object::toString)
            .collect(Collectors.joining(", ")) + ".";
    }

    private ResponseEntity<ErroResponseDTO> resposta(HttpStatus status, String mensagem,
                                                     HttpServletRequest request, Map<String, String> erros) {
        ErroResponseDTO corpo = new ErroResponseDTO(
            LocalDateTime.now(), status.value(), mensagem, request.getRequestURI(), erros);
        return ResponseEntity.status(status).body(corpo);
    }
}
