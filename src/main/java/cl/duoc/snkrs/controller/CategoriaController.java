package cl.duoc.snkrs.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.snkrs.dto.Dtos.CategoriaRequest;
import cl.duoc.snkrs.dto.Dtos.CategoriaResponse;
import cl.duoc.snkrs.service.CategoriaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/categorias")
@Tag(name = "Categorías", description = "Marcas o categorías de los productos")
public class CategoriaController {

    private final CategoriaService categorias;

    public CategoriaController(CategoriaService categorias) {
        this.categorias = categorias;
    }

    @GetMapping
    @Operation(summary = "Lista las categorías (público)")
    public List<CategoriaResponse> listar() {
        return categorias.listar().stream().map(CategoriaResponse::desde).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una categoría (público)")
    public CategoriaResponse obtener(@PathVariable Long id) {
        return CategoriaResponse.desde(categorias.obtener(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Crea una categoría (solo admin)")
    public CategoriaResponse crear(@Valid @RequestBody CategoriaRequest r) {
        return CategoriaResponse.desde(categorias.crear(r.nombre()));
    }

    @PutMapping("/{id}")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Actualiza una categoría (solo admin)")
    public CategoriaResponse actualizar(@PathVariable Long id, @Valid @RequestBody CategoriaRequest r) {
        return CategoriaResponse.desde(categorias.actualizar(id, r.nombre()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Elimina una categoría sin productos (solo admin)")
    public void eliminar(@PathVariable Long id) {
        categorias.eliminar(id);
    }
}
