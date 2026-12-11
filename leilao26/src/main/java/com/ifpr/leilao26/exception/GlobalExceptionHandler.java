package com.ifpr.leilao26.exception;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mail.MailException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.server.ResponseStatusException;

import com.ifpr.leilao26.dto.CampoErroDTO;
import com.ifpr.leilao26.dto.ErroResponseDTO;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.MismatchedInputException;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResponseDTO> tratarValidacao(MethodArgumentNotValidException ex,
                                                           HttpServletRequest request) {
        Map<String, String> porCampo = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().stream()
            .sorted(Comparator.comparing(FieldError::getField))
            .forEach(erro -> porCampo.putIfAbsent(erro.getField(), mensagemDoCampo(erro)));
        ex.getBindingResult().getGlobalErrors()
            .forEach(erro -> porCampo.putIfAbsent(erro.getObjectName(), erro.getDefaultMessage()));
        return respostaDeValidacao(porCampo, request);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErroResponseDTO> tratarValidacaoDeParametros(HandlerMethodValidationException ex,
                                                                       HttpServletRequest request) {
        Map<String, String> porCampo = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(resultado -> {
            String campo = resultado.getMethodParameter().getParameterName();
            resultado.getResolvableErrors().forEach(erro ->
                porCampo.putIfAbsent(campo != null ? campo : "parametro", erro.getDefaultMessage()));
        });
        return respostaDeValidacao(porCampo, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResponseDTO> tratarCorpoInvalido(HttpMessageNotReadableException ex,
                                                               HttpServletRequest request) {
        JacksonException erroJackson = encontrarErroJackson(ex);
        String campo = erroJackson != null ? caminhoDoCampo(erroJackson) : null;

        if (campo == null) {
            return resposta(HttpStatus.BAD_REQUEST, "CORPO_INVALIDO",
                "Corpo da requisição inválido ou mal formatado.", request, null);
        }

        Class<?> tipo = erroJackson instanceof MismatchedInputException m ? m.getTargetType() : null;
        String mensagem = "Valor inválido para o campo '" + campo + "'." + valoresAceitos(tipo);
        return resposta(HttpStatus.BAD_REQUEST, "CORPO_INVALIDO", mensagem, request,
            List.of(new CampoErroDTO(campo, mensagem)));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResponseDTO> tratarParametroInvalido(MethodArgumentTypeMismatchException ex,
                                                                   HttpServletRequest request) {
        String mensagem = "Valor inválido para o parâmetro '" + ex.getName() + "': " + ex.getValue() + "."
            + valoresAceitos(ex.getRequiredType());
        return resposta(HttpStatus.BAD_REQUEST, "PARAMETRO_INVALIDO", mensagem, request,
            List.of(new CampoErroDTO(ex.getName(), mensagem)));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErroResponseDTO> tratarParametroAusente(MissingServletRequestParameterException ex,
                                                                  HttpServletRequest request) {
        String mensagem = "Informe o parâmetro '" + ex.getParameterName() + "'.";
        return resposta(HttpStatus.BAD_REQUEST, "PARAMETRO_AUSENTE", mensagem, request,
            List.of(new CampoErroDTO(ex.getParameterName(), mensagem)));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    public ResponseEntity<ErroResponseDTO> tratarArquivoAusente(MissingServletRequestPartException ex,
                                                                HttpServletRequest request) {
        String mensagem = "Envie o arquivo no campo '" + ex.getRequestPartName() + "'.";
        return resposta(HttpStatus.BAD_REQUEST, "PARAMETRO_AUSENTE", mensagem, request,
            List.of(new CampoErroDTO(ex.getRequestPartName(), mensagem)));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErroResponseDTO> tratarArquivoGrande(MaxUploadSizeExceededException ex,
                                                               HttpServletRequest request) {
        return resposta(HttpStatus.CONTENT_TOO_LARGE, "ARQUIVO_MUITO_GRANDE",
            RespostaErro.mensagemPara(413), request, null);
    }

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResponseDTO> tratarNaoEncontrado(RecursoNaoEncontradoException ex,
                                                               HttpServletRequest request) {
        return resposta(HttpStatus.NOT_FOUND, "NAO_ENCONTRADO", ex.getMessage(), request, null);
    }

    @ExceptionHandler(ConflitoException.class)
    public ResponseEntity<ErroResponseDTO> tratarConflito(ConflitoException ex, HttpServletRequest request) {
        return resposta(HttpStatus.CONFLICT, "CONFLITO", ex.getMessage(), request, null);
    }

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<ErroResponseDTO> tratarRegraNegocio(RegraNegocioException ex,
                                                              HttpServletRequest request) {
        return resposta(HttpStatus.BAD_REQUEST, "REGRA_NEGOCIO", ex.getMessage(), request, null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErroResponseDTO> tratarArgumentoInvalido(IllegalArgumentException ex,
                                                                   HttpServletRequest request) {
        log.warn("Argumento inválido em {}: {}", request.getRequestURI(), ex.getMessage());
        return resposta(HttpStatus.BAD_REQUEST, "REQUISICAO_INVALIDA",
            RespostaErro.mensagemPara(400), request, null);
    }

    @ExceptionHandler(NaoAutenticadoException.class)
    public ResponseEntity<ErroResponseDTO> tratarNaoAutenticado(NaoAutenticadoException ex,
                                                                HttpServletRequest request) {
        return resposta(HttpStatus.UNAUTHORIZED, "NAO_AUTENTICADO", ex.getMessage(), request, null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErroResponseDTO> tratarFalhaAutenticacao(AuthenticationException ex,
                                                                   HttpServletRequest request) {
        String mensagem;
        if (ex instanceof BadCredentialsException) {
            mensagem = "Usuário ou senha inválidos.";
        } else if (ex instanceof DisabledException) {
            mensagem = "Esta conta está desativada.";
        } else {
            mensagem = "Não foi possível autenticar. Verifique os dados e tente novamente.";
        }
        return resposta(HttpStatus.UNAUTHORIZED, "NAO_AUTENTICADO", mensagem, request, null);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErroResponseDTO> tratarAcessoNegado(AccessDeniedException ex,
                                                              HttpServletRequest request) {
        String mensagem = ex.getMessage();
        if (mensagem == null || mensagem.isBlank() || mensagem.equalsIgnoreCase("Access Denied")) {
            mensagem = RespostaErro.mensagemPara(403);
        }
        return resposta(HttpStatus.FORBIDDEN, "ACESSO_NEGADO", mensagem, request, null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResponseDTO> tratarIntegridade(DataIntegrityViolationException ex,
                                                             HttpServletRequest request) {
        log.warn("Violação de integridade em {}: {}", request.getRequestURI(), ex.getMostSpecificCause().getMessage());
        return resposta(HttpStatus.CONFLICT, "INTEGRIDADE",
            "Não é possível concluir a operação: existem registros vinculados ou dados duplicados.",
            request, null);
    }

    @ExceptionHandler(MailException.class)
    public ResponseEntity<ErroResponseDTO> tratarFalhaEmail(MailException ex, HttpServletRequest request) {
        log.error("Falha ao enviar e-mail", ex);
        return resposta(HttpStatus.SERVICE_UNAVAILABLE, "SERVICO_INDISPONIVEL",
            "Não foi possível enviar o e-mail agora. Tente novamente mais tarde.", request, null);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErroResponseDTO> tratarStatus(ResponseStatusException ex, HttpServletRequest request) {
        int status = ex.getStatusCode().value();
        String mensagem = ex.getReason() != null ? ex.getReason() : RespostaErro.mensagemPara(status);
        return resposta(ex.getStatusCode(), RespostaErro.codigoPara(status), mensagem, request, null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResponseDTO> tratarErroGeral(Exception ex, HttpServletRequest request) {
        if (ex instanceof ErrorResponse erroSpring) {
            int status = erroSpring.getStatusCode().value();
            if (status >= 500) {
                log.error("Erro em {}", request.getRequestURI(), ex);
            }
            return resposta(erroSpring.getStatusCode(), RespostaErro.codigoPara(status),
                RespostaErro.mensagemPara(status), request, null);
        }
        log.error("Erro inesperado em {}", request.getRequestURI(), ex);
        return resposta(HttpStatus.INTERNAL_SERVER_ERROR, "ERRO_INTERNO",
            RespostaErro.mensagemPara(500), request, null);
    }

    private ResponseEntity<ErroResponseDTO> respostaDeValidacao(Map<String, String> porCampo,
                                                                HttpServletRequest request) {
        List<CampoErroDTO> campos = new ArrayList<>();
        porCampo.forEach((campo, mensagem) -> campos.add(new CampoErroDTO(campo, mensagem)));
        String mensagem = campos.isEmpty()
            ? "Dados inválidos."
            : campos.stream().map(CampoErroDTO::mensagem).collect(Collectors.joining(" "));
        return resposta(HttpStatus.BAD_REQUEST, "VALIDACAO", mensagem, request, campos);
    }

    private String mensagemDoCampo(FieldError erro) {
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

    private ResponseEntity<ErroResponseDTO> resposta(HttpStatusCode status, String codigo, String mensagem,
                                                     HttpServletRequest request, List<CampoErroDTO> campos) {
        ErroResponseDTO corpo = ErroResponseDTO.de(status.value(), codigo, mensagem, request.getRequestURI(), campos);
        return ResponseEntity.status(status).body(corpo);
    }
}
