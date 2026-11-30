package cl.duoc.snkrs.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.snkrs.dto.Dtos.ProductoRequest;
import cl.duoc.snkrs.dto.Dtos.ProductoResponse;
import cl.duoc.snkrs.model.Rol;
import cl.duoc.snkrs.model.Usuario;
import cl.duoc.snkrs.service.ProductoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/productos")
@Tag(name = "Productos", description = "Catálogo de zapatillas")
public class ProductoController {

    private final ProductoService productos;

    public ProductoController(ProductoService productos) {
        this.productos = productos;
    }

    // Los productos ocultos solo los ven el administrador y el vendedor.
    private boolean verOcultos(Usuario usuario) {
        return usuario != null && usuario.getRol() != Rol.CLIENTE;
    }

    @GetMapping
    @Operation(summary = "Lista los productos (público). Con sesión de admin o vendedor incluye los ocultos")
    public List<ProductoResponse> listar(@AuthenticationPrincipal Usuario usuario) {
        return productos.listar(verOcultos(usuario)).stream().map(ProductoResponse::desde).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de un producto (público)")
    public ProductoResponse obtener(@PathVariable Long id, @AuthenticationPrincipal Usuario usuario) {
        return ProductoResponse.desde(productos.obtener(id, verOcultos(usuario)));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Crea un producto (solo admin)")
    public ProductoResponse crear(@Valid @RequestBody ProductoRequest r) {
        return ProductoResponse.desde(productos.crear(r));
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Actualiza un producto (solo admin)")
    public ProductoResponse actualizar(@PathVariable Long id, @Valid @RequestBody ProductoRequest r) {
        return ProductoResponse.desde(productos.actualizar(id, r));
    }

    @PatchMapping("/{id}/activo")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Oculta o muestra un producto en la tienda (solo admin)")
    public ProductoResponse alternarActivo(@PathVariable Long id) {
        return ProductoResponse.desde(productos.alternarActivo(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Elimina un producto (solo admin)")
    public void eliminar(@PathVariable Long id) {
        productos.eliminar(id);
    }
}
