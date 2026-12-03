package com.maxsoft.application.seguridad;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Claves con BCrypt. Una clave vieja en texto plano todavía se acepta, pero
 * {@link #upgradeEncoding} pide cifrarla: al entrar bien se guarda cifrada.
 */
public class ClaveCodificador implements PasswordEncoder {

    /** Largo mínimo de una clave nueva. */
    public static final int LARGO_MINIMO = 6;

    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();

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
        return MessageDigest.isEqual(guardada.getBytes(StandardCharsets.UTF_8),
                clave.toString().getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public boolean upgradeEncoding(String guardada) {
        return guardada != null && !guardada.isEmpty() && !esBcrypt(guardada);
    }

    public static boolean esBcrypt(String guardada) {
        return guardada != null
                && (guardada.startsWith("$2a$") || guardada.startsWith("$2b$") || guardada.startsWith("$2y$"));
    }
}
