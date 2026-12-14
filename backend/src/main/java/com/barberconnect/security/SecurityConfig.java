package com.barberconnect.security;

import com.barberconnect.config.JwtProperties;
import com.barberconnect.config.SegurancaProperties;
import com.barberconnect.exception.Problemas;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.time.Clock;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Autorização em três camadas (arquitetura.md §7.3). Esta classe cuida da primeira (rotas);
 * a segunda é o @PreAuthorize nos controllers; a terceira, a propriedade nos services.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String[] GET_PUBLICOS = {
        "/api/barbearias", "/api/barbearias/destaques", "/api/barbearias/filtros", "/api/barbearias/{id:\\d+}",
        "/api/barbeiros", "/api/barbeiros/{id:\\d+}",
        "/api/servicos", "/api/servicos/{id:\\d+}",
        "/api/horarios-funcionamento",
        "/api/disponibilidade", "/api/disponibilidade/dias",
        "/uploads/barbearias/**"
    };

    @Bean
    public SecurityFilterChain filtroDeSeguranca(HttpSecurity http, UsuarioJwtAuthenticationConverter conversor,
                                                 JsonAuthenticationEntryPoint naoAutenticado,
                                                 JsonAccessDeniedHandler acessoNegado,
                                                 Problemas problemas) throws Exception {
        http
                // Autenticação por cabeçalho Bearer, sem cookies de sessão: CSRF não se aplica (ADR-02)
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> { })
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, GET_PUBLICOS).permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(conversor))
                        .authenticationEntryPoint(naoAutenticado)
                        .accessDeniedHandler(acessoNegado))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(naoAutenticado)
                        .accessDeniedHandler(acessoNegado))
                .addFilterAfter(new SenhaProvisoriaFilter(problemas), BearerTokenAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder(SegurancaProperties seguranca) {
        return new BCryptPasswordEncoder(seguranca.bcryptCusto());
    }

    @Bean
    public JwtEncoder jwtEncoder(JwtProperties propriedades) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(chave(propriedades)));
    }

    @Bean
    public JwtDecoder jwtDecoder(JwtProperties propriedades, Clock clock) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(chave(propriedades))
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        JwtTimestampValidator validadeTemporal = new JwtTimestampValidator();
        validadeTemporal.setClock(clock);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                validadeTemporal, new JwtIssuerValidator(propriedades.emissor())));
        return decoder;
    }

    private static SecretKey chave(JwtProperties propriedades) {
        return new SecretKeySpec(propriedades.chave(), "HmacSHA256");
    }
}
