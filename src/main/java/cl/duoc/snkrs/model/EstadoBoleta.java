package cl.duoc.snkrs.model;

import com.fasterxml.jackson.annotation.JsonValue;

import org.springframework.http.HttpStatus;

import cl.duoc.snkrs.exception.ApiException;

public enum EstadoBoleta {
    PAGADO("Pagado"),
    ENVIADO("Enviado"),
    ENTREGADO("Entregado"),
    CANCELADO("Cancelado");

    private final String etiqueta;

    EstadoBoleta(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    @JsonValue
    public String getEtiqueta() {
        return etiqueta;
    }

    public static EstadoBoleta desde(String texto) {
        if (texto != null) {
            for (EstadoBoleta e : values()) {
                if (e.etiqueta.equalsIgnoreCase(texto.trim()) || e.name().equalsIgnoreCase(texto.trim())) {
                    return e;
                }
            }
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "Estado no válido.");
    }
}
