package cl.duoc.snkrs.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonAlias;

import cl.duoc.snkrs.model.Boleta;
import cl.duoc.snkrs.model.Categoria;
import cl.duoc.snkrs.model.DetalleBoleta;
import cl.duoc.snkrs.model.EstadoBoleta;
import cl.duoc.snkrs.model.Producto;
import cl.duoc.snkrs.model.Rol;
import cl.duoc.snkrs.model.Usuario;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class Dtos {

    private Dtos() {
    }

    // ---------- Autenticación ----------

    public record RegistroRequest(
            @NotBlank(message = "Escribe tu nombre (mínimo 3 letras).")
            @Size(min = 3, message = "Escribe tu nombre (mínimo 3 letras).")
            String nombre,
            @NotBlank(message = "Escribe un correo válido.")
            @Pattern(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "Escribe un correo válido.")
            String email,
            @JsonAlias("clave")
            @NotBlank(message = "La contraseña debe tener al menos 6 caracteres.")
            @Size(min = 6, message = "La contraseña debe tener al menos 6 caracteres.")
            String password) {
    }

    public record IngresoRequest(
            @NotBlank(message = "Escribe un correo válido.") String email,
            @JsonAlias("clave")
            @NotBlank(message = "Escribe tu contraseña.") String password) {
    }

    public record TokenResponse(String token, String tipo, UsuarioResponse usuario) {
    }

    public record SesionResponse(UsuarioResponse usuario) {
    }

    // ---------- Usuarios ----------

    public record UsuarioResponse(Long id, String nombre, String email, Rol rol, Instant creado) {
        public static UsuarioResponse desde(Usuario u) {
            return new UsuarioResponse(u.getId(), u.getNombre(), u.getEmail(), u.getRol(), u.getCreado());
        }
    }

    public record RolRequest(@NotBlank(message = "Indica el rol.") String rol) {
    }

    // ---------- Categorías ----------

    public record CategoriaRequest(
            @NotBlank(message = "Indica el nombre de la categoría.")
            @Size(min = 2, max = 60, message = "El nombre debe tener entre 2 y 60 caracteres.")
            String nombre) {
    }

    public record CategoriaResponse(Long id, String nombre) {
        public static CategoriaResponse desde(Categoria c) {
            return new CategoriaResponse(c.getId(), c.getNombre());
        }
    }

    // ---------- Productos ----------

    public record ProductoRequest(
            @NotBlank(message = "Escribe un nombre de al menos 3 letras.")
            @Size(min = 3, message = "Escribe un nombre de al menos 3 letras.")
            String nombre,
            Long categoriaId,
            String marca,
            @NotNull(message = "El precio debe ser mayor a 0.")
            @DecimalMin(value = "0.0", inclusive = false, message = "El precio debe ser mayor a 0.")
            BigDecimal precio,
            @NotNull(message = "El stock debe ser un número entero, 0 o más.")
            @Min(value = 0, message = "El stock debe ser un número entero, 0 o más.")
            Integer stock,
            @Pattern(regexp = "^$|^https?://.*", message = "La URL debe empezar con http:// o https://.")
            String imagen,
            String color,
            String acento,
            String descripcion,
            @NotEmpty(message = "Elige al menos una talla.")
            List<String> tallas,
            Boolean destacado,
            Boolean activo) {
    }

    public record ProductoResponse(
            Long id, String nombre, CategoriaResponse categoria, BigDecimal precio, int stock,
            String imagen, String color, String acento, String descripcion, List<String> tallas,
            boolean destacado, boolean activo) {
        public static ProductoResponse desde(Producto p) {
            return new ProductoResponse(
                    p.getId(), p.getNombre(), CategoriaResponse.desde(p.getCategoria()),
                    p.getPrecio(), p.getStock(), p.getImagen(), p.getColor(), p.getAcento(),
                    p.getDescripcion(), p.getTallas(), p.isDestacado(), p.isActivo());
        }
    }

    // ---------- Boletas ----------

    public record ItemRequest(
            @NotNull(message = "Hay un producto inválido en el carrito.") Long productoId,
            @NotBlank(message = "Hay un producto inválido en el carrito.") String talla,
            @NotNull(message = "Hay un producto inválido en el carrito.")
            @Min(value = 1, message = "Hay un producto inválido en el carrito.")
            Integer cantidad) {
    }

    public record BoletaRequest(
            @NotBlank(message = "La dirección de envío debe tener al menos 5 caracteres.")
            @Size(min = 5, message = "La dirección de envío debe tener al menos 5 caracteres.")
            String direccion,
            @NotEmpty(message = "La compra no tiene productos.")
            List<@Valid ItemRequest> detalles) {
    }

    public record EstadoRequest(@NotBlank(message = "Indica el estado.") String estado) {
    }

    public record DetalleResponse(
            Long productoId, String nombreProducto, String categoria, String talla, int cantidad,
            BigDecimal precioUnitario) {
        public static DetalleResponse desde(DetalleBoleta d) {
            Long productoId = d.getProducto() == null ? null : d.getProducto().getId();
            return new DetalleResponse(
                    productoId, d.getNombre(), d.getMarca(), d.getTalla(), d.getCantidad(), d.getPrecio());
        }
    }

    public record UsuarioResumen(Long id, String nombre, String email) {
    }

    public record BoletaResponse(
            Long id, String codigo, UsuarioResumen usuario, String direccion, BigDecimal total,
            EstadoBoleta estado, Instant fecha, List<DetalleResponse> detalles) {
        public static BoletaResponse desde(Boleta b) {
            // Si la cuenta se eliminó, la boleta conserva el nombre que tenía el cliente.
            UsuarioResumen usuario = b.getUsuario() == null
                    ? new UsuarioResumen(null, b.getUsuarioNombre(), null)
                    : new UsuarioResumen(b.getUsuario().getId(), b.getUsuarioNombre(), b.getUsuario().getEmail());
            return new BoletaResponse(
                    b.getId(), String.format("BOL-%04d", b.getId()), usuario, b.getDireccion(),
                    b.getTotal(), b.getEstado(), b.getFecha(),
                    b.getDetalles().stream().map(DetalleResponse::desde).toList());
        }
    }
}
