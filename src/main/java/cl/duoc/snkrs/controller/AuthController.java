package cl.duoc.snkrs.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.snkrs.dto.Dtos.IngresoRequest;
import cl.duoc.snkrs.dto.Dtos.RegistroRequest;
import cl.duoc.snkrs.dto.Dtos.SesionResponse;
import cl.duoc.snkrs.dto.Dtos.TokenResponse;
import cl.duoc.snkrs.dto.Dtos.UsuarioResponse;
import cl.duoc.snkrs.model.Usuario;
import cl.duoc.snkrs.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Autenticación", description = "Registro, inicio de sesión y renovación del token JWT")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crea una cuenta de cliente y abre sesión")
    public TokenResponse register(@Valid @RequestBody RegistroRequest r) {
        return auth.registrar(r);
    }

    @PostMapping("/login")
    @Operation(summary = "Inicia sesión y entrega el token JWT")
    public TokenResponse login(@Valid @RequestBody IngresoRequest r) {
        return auth.ingresar(r);
    }

    @PostMapping("/refresh")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Entrega un token nuevo a partir del token vigente, dentro de la duración máxima de la sesión")
    public TokenResponse refresh(@RequestHeader(HttpHeaders.AUTHORIZATION) String autorizacion) {
        return auth.renovar(autorizacion.replaceFirst("^Bearer ", ""));
    }

    @GetMapping("/yo")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Devuelve el usuario de la sesión actual")
    public SesionResponse yo(@AuthenticationPrincipal Usuario usuario) {
        return new SesionResponse(UsuarioResponse.desde(usuario));
    }
}
