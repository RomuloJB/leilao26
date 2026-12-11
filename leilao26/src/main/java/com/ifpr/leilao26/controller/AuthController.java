package com.ifpr.leilao26.controller;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ifpr.leilao26.dto.AlterarSenhaRequest;
import com.ifpr.leilao26.dto.AuthResponse;
import com.ifpr.leilao26.dto.AuthResultado;
import com.ifpr.leilao26.dto.CadastroRequest;
import com.ifpr.leilao26.dto.LoginRequest;
import com.ifpr.leilao26.dto.RecuperarSenhaRequest;
import com.ifpr.leilao26.exception.NaoAutenticadoException;
import com.ifpr.leilao26.model.Pessoa;
import com.ifpr.leilao26.service.AuthService;
import com.ifpr.leilao26.service.PessoaService;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/auth")
@CrossOrigin
public class AuthController {

    private static final String COOKIE_REFRESH_TOKEN = "refreshToken";
    private static final String SESSAO_EXPIRADA = "Sessão expirada. Faça login novamente.";

    @Autowired
    private AuthService authService;

    @Autowired
    private PessoaService pessoaService;

    @Value("${jwt.refresh.expiration}")
    private long refreshExpiration;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
        AuthResultado resultado = authService.autenticar(request);
        adicionarCookieRefreshToken(response, resultado.refreshToken());
        return ResponseEntity.ok(resultado.dados());
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(name = COOKIE_REFRESH_TOKEN, required = false) String refreshToken,
            HttpServletResponse response) {
        if (refreshToken == null) {
            throw new NaoAutenticadoException(SESSAO_EXPIRADA);
        }
        AuthResultado resultado;
        try {
            resultado = authService.renovar(refreshToken);
        } catch (RuntimeException e) {
            removerCookieRefreshToken(response);
            throw new NaoAutenticadoException(SESSAO_EXPIRADA);
        }
        adicionarCookieRefreshToken(response, resultado.refreshToken());
        return ResponseEntity.ok(resultado.dados());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = COOKIE_REFRESH_TOKEN, required = false) String refreshToken,
            HttpServletResponse response) {
        if (refreshToken != null) {
            authService.logout(refreshToken);
        }
        removerCookieRefreshToken(response);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> usuarioLogado(@AuthenticationPrincipal Pessoa pessoaLogada) {
        List<String> roles = pessoaLogada.getAuthorities().stream()
            .map(a -> a.getAuthority().replace("ROLE_", ""))
            .toList();
        return ResponseEntity.ok(Map.of(
            "id", pessoaLogada.getId(),
            "username", pessoaLogada.getUsername(),
            "roles", roles));
    }

    @PostMapping("/registrar")
    @Transactional
    public ResponseEntity<AuthResponse> registrar(@Valid @RequestBody CadastroRequest request,
                                                  HttpServletResponse response) {
        Pessoa pessoaSalva = pessoaService.cadastrar(request.getUsername(), request.getEmail(), request.getSenha());
        AuthResultado resultado = authService.iniciarSessao(pessoaSalva);
        adicionarCookieRefreshToken(response, resultado.refreshToken());
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado.dados());
    }

    @PostMapping("/recuperar-senha")
    public ResponseEntity<Map<String, String>> recuperarSenha(@Valid @RequestBody RecuperarSenhaRequest request) {
        pessoaService.gerarCodigoRecuperacao(request.getEmail());
        return ResponseEntity.ok(Map.of("message",
            "Se o e-mail informado estiver cadastrado, um código de recuperação foi enviado."));
    }

    @PostMapping("/alterar-senha")
    public ResponseEntity<Map<String, String>> alterarSenha(@Valid @RequestBody AlterarSenhaRequest request) {
        pessoaService.alterarSenhaComCodigo(request.getEmail(), request.getCodigo(), request.getNovaSenha());
        return ResponseEntity.ok(Map.of("message", "Senha alterada com sucesso."));
    }

    private void adicionarCookieRefreshToken(HttpServletResponse response, String refreshToken) {
        ResponseCookie cookie = ResponseCookie.from(COOKIE_REFRESH_TOKEN, refreshToken)
            .httpOnly(true)
            .secure(false)
            .sameSite("Lax")
            .path("/auth")
            .maxAge(Duration.ofMillis(refreshExpiration))
            .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void removerCookieRefreshToken(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(COOKIE_REFRESH_TOKEN, "")
            .httpOnly(true).secure(false).sameSite("Lax")
            .path("/auth")
            .maxAge(0)
            .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
