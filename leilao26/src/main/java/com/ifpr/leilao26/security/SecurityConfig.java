package com.ifpr.leilao26.security;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@EnableWebSecurity
@EnableMethodSecurity
@Configuration
public class SecurityConfig {

    private static final String ADMIN = "ADMIN";
    private static final String COMPRADOR = "COMPRADOR";
    private static final String VENDEDOR = "VENDEDOR";

    @Bean
    public BCryptPasswordEncoder bCryptPasswordEncoder(){
        return new BCryptPasswordEncoder();
    }

    @Autowired
    private JwtAuthenticationFilter jwtAuthFilter;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private ErroSegurancaHandler erroSegurancaHandler;

    @Value("${app.cors.allowed-origins}")
    private String[] origensPermitidas;

    @Bean
    public AuthenticationProvider authenticationProvider (){
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(bCryptPasswordEncoder());
        return provider;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(origensPermitidas));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(erroSegurancaHandler)
                .accessDeniedHandler(erroSegurancaHandler))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/error").permitAll()

                .requestMatchers(HttpMethod.GET, "/auth/me").authenticated()
                .requestMatchers("/auth/**").permitAll()

                .requestMatchers(HttpMethod.GET, "/pessoa/buscar").hasRole(ADMIN)
                .requestMatchers(HttpMethod.GET, "/pessoa/buscar/id/*").authenticated()
                .requestMatchers(HttpMethod.POST, "/pessoa/registrar").hasRole(ADMIN)
                .requestMatchers(HttpMethod.PUT, "/pessoa/atualizar/*").authenticated()
                .requestMatchers(HttpMethod.PUT, "/pessoa/trocar-senha").authenticated()
                .requestMatchers(HttpMethod.DELETE, "/pessoa/excluir/*").hasRole(ADMIN)
                .requestMatchers("/pessoa/**").hasRole(ADMIN)

                .requestMatchers("/perfil/**").hasRole(ADMIN)
                .requestMatchers("/pessoa-perfil/**").hasRole(ADMIN)

                .requestMatchers(HttpMethod.GET, "/leilao/buscar/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/leilao/registrar").hasAnyRole(COMPRADOR, VENDEDOR, ADMIN)
                .requestMatchers(HttpMethod.PUT, "/leilao/atualizar/**").hasAnyRole(COMPRADOR, VENDEDOR, ADMIN)
                .requestMatchers(HttpMethod.DELETE, "/leilao/excluir/**").hasAnyRole(COMPRADOR, VENDEDOR, ADMIN)

                .requestMatchers(HttpMethod.POST, "/lance/registrar").hasAnyRole(COMPRADOR, VENDEDOR)
                .requestMatchers(HttpMethod.GET, "/lance/buscar/leilao/**").permitAll()
                .requestMatchers(HttpMethod.DELETE, "/lance/excluir/**").hasRole(ADMIN)

                .requestMatchers(HttpMethod.PUT, "/pagamento/atualizar/**").hasRole(ADMIN)
                .requestMatchers(HttpMethod.DELETE, "/pagamento/excluir/**").hasRole(ADMIN)

                .requestMatchers(HttpMethod.GET, "/categoria/buscar/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/categoria/registrar").hasRole(ADMIN)
                .requestMatchers(HttpMethod.PUT, "/categoria/atualizar/**").hasRole(ADMIN)
                .requestMatchers(HttpMethod.DELETE, "/categoria/excluir/**").hasRole(ADMIN)

                .requestMatchers(HttpMethod.GET, "/imagem/arquivo/**").permitAll()
                .requestMatchers(HttpMethod.GET, "/uploads/**").permitAll()

                .requestMatchers("/admin/**").hasRole(ADMIN)
                .anyRequest().authenticated()
            )
            .authenticationProvider(authenticationProvider())
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
