package com.maxsoft.application.seguridad;

import com.maxsoft.application.view.login.LoginView;
import com.vaadin.flow.spring.security.VaadinSecurityConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Todo el sistema exige haber iniciado sesión. Cada vista declara quién la
 * puede abrir ({@code @PermitAll}: cualquier usuario que entró); la de login
 * es la única anónima.
 */
@Configuration
@EnableWebSecurity
public class SeguridadConfig {

    @Bean
    SecurityFilterChain cadenaDeSeguridad(HttpSecurity http) throws Exception {
        // Archivos estáticos de META-INF/resources (imágenes, sonidos del POS)
        http.authorizeHttpRequests(a -> a.requestMatchers("/images/**", "/sounds/**", "/icons/**").permitAll());
        http.with(VaadinSecurityConfigurer.vaadin(), vaadin -> vaadin.loginView(LoginView.class));
        return http.build();
    }

    /** BCrypt; las claves viejas en texto plano se cifran al entrar bien. */
    @Bean
    PasswordEncoder codificadorDeClaves() {
        return new ClaveCodificador();
    }
}
