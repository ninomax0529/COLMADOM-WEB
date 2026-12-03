package com.maxsoft.application.seguridad;

import com.maxsoft.application.view.login.LoginView;
import com.vaadin.flow.spring.security.VaadinSecurityConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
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

    /**
     * BCrypt para las claves nuevas; mientras no se migren (fase 2) también
     * acepta las guardadas en texto plano.
     */
    @Bean
    PasswordEncoder codificadorDeClaves() {
        BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();
        return new PasswordEncoder() {
            @Override
            public String encode(CharSequence clave) {
                return bcrypt.encode(clave);
            }

            @Override
            public boolean matches(CharSequence clave, String guardada) {
                if (clave == null || guardada == null || guardada.isEmpty()) {
                    return false;
                }
                if (esBcrypt(guardada)) {
                    return bcrypt.matches(clave, guardada);
                }
                return java.security.MessageDigest.isEqual(
                        guardada.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                        clave.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            }
        };
    }

    static boolean esBcrypt(String guardada) {
        return guardada.startsWith("$2a$") || guardada.startsWith("$2b$") || guardada.startsWith("$2y$");
    }
}
