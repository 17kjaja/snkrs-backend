package cl.duoc.snkrs.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.snkrs.dto.Dtos.BoletaRequest;
import cl.duoc.snkrs.dto.Dtos.BoletaResponse;
import cl.duoc.snkrs.dto.Dtos.EstadoRequest;
import cl.duoc.snkrs.model.Usuario;
import cl.duoc.snkrs.service.BoletaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/boletas")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Boletas", description = "Compras (órdenes) de la tienda")
public class BoletaController {

    private final BoletaService boletas;

    public BoletaController(BoletaService boletas) {
        this.boletas = boletas;
    }

    @GetMapping
    @Operation(summary = "Lista todas las boletas (solo admin y vendedor)")
    public List<BoletaResponse> listar() {
        return boletas.listar().stream().map(BoletaResponse::desde).toList();
    }

    @GetMapping("/mias")
    @Operation(summary = "Lista las boletas del usuario con sesión")
    public List<BoletaResponse> mias(@AuthenticationPrincipal Usuario usuario) {
        return boletas.listarPropias(usuario).stream().map(BoletaResponse::desde).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de una boleta (admin, vendedor o su dueño)")
    public BoletaResponse obtener(@PathVariable Long id, @AuthenticationPrincipal Usuario usuario) {
        return BoletaResponse.desde(boletas.obtener(id, usuario));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crea una boleta (compra) y descuenta el stock. Solo cliente y admin")
    public BoletaResponse crear(@AuthenticationPrincipal Usuario usuario, @Valid @RequestBody BoletaRequest r) {
        return BoletaResponse.desde(boletas.crear(usuario, r));
    }

    @PatchMapping("/{id}/estado")
    @Operation(summary = "Cambia el estado de una boleta; al cancelar devuelve el stock (solo admin)")
    public BoletaResponse cambiarEstado(@PathVariable Long id, @Valid @RequestBody EstadoRequest r) {
        return BoletaResponse.desde(boletas.cambiarEstado(id, r.estado()));
    }
}
