package cl.duoc.snkrs.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.snkrs.dto.Dtos.RolRequest;
import cl.duoc.snkrs.dto.Dtos.UsuarioResponse;
import cl.duoc.snkrs.model.Usuario;
import cl.duoc.snkrs.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/usuarios")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Usuarios", description = "Gestión de usuarios y roles (solo administrador)")
public class UsuarioController {

    private final UsuarioService usuarios;

    public UsuarioController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping
    @Operation(summary = "Lista los usuarios")
    public List<UsuarioResponse> listar() {
        return usuarios.listar().stream().map(UsuarioResponse::desde).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de un usuario")
    public UsuarioResponse obtener(@PathVariable Long id) {
        return UsuarioResponse.desde(usuarios.obtener(id));
    }

    @PatchMapping("/{id}/rol")
    @Operation(summary = "Cambia el rol de un usuario (admin, vendedor o cliente)")
    public UsuarioResponse cambiarRol(@PathVariable Long id, @Valid @RequestBody RolRequest r) {
        return UsuarioResponse.desde(usuarios.cambiarRol(id, r.rol()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Elimina un usuario. Sus boletas se conservan")
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal Usuario actual) {
        usuarios.eliminar(id, actual);
    }
}
