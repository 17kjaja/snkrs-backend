package cl.duoc.snkrs.model;

import org.springframework.http.HttpStatus;

import cl.duoc.snkrs.exception.ApiException;

public enum Rol {
    ADMIN, VENDEDOR, CLIENTE;

    public static Rol desde(String texto) {
        try {
            return Rol.valueOf(texto.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Rol no válido.");
        }
    }
}
