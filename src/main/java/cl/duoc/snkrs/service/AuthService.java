package cl.duoc.snkrs.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.snkrs.dto.Dtos.IngresoRequest;
import cl.duoc.snkrs.dto.Dtos.RegistroRequest;
import cl.duoc.snkrs.dto.Dtos.TokenResponse;
import cl.duoc.snkrs.dto.Dtos.UsuarioResponse;
import cl.duoc.snkrs.exception.ApiException;
import cl.duoc.snkrs.model.Rol;
import cl.duoc.snkrs.model.Usuario;
import cl.duoc.snkrs.repository.UsuarioRepository;
import cl.duoc.snkrs.security.JwtService;

@Service
public class AuthService {

    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwt) {
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @Transactional
    public TokenResponse registrar(RegistroRequest r) {
        String nombre = r.nombre().trim();
        String correo = r.email().trim().toLowerCase();
        if (nombre.length() < 3) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Escribe tu nombre (mínimo 3 letras).");
        }
        if (usuarios.existsByEmail(correo)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo.");
        }
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setEmail(correo);
        u.setClave(encoder.encode(r.password()));
        u.setRol(Rol.CLIENTE);
        Usuario guardado = usuarios.save(u);
        return new TokenResponse(jwt.crearAcceso(guardado), "Bearer", UsuarioResponse.desde(guardado));
    }

    @Transactional(readOnly = true)
    public TokenResponse ingresar(IngresoRequest r) {
        Usuario u = usuarios.findByEmail(r.email().trim().toLowerCase()).orElse(null);
        if (u == null || !encoder.matches(r.password(), u.getClave())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas.");
        }
        return new TokenResponse(jwt.crearAcceso(u), "Bearer", UsuarioResponse.desde(u));
    }

    @Transactional(readOnly = true)
    public TokenResponse renovar(String tokenActual) {
        JwtService.Sesion sesion = jwt.leer(tokenActual)
                .filter(s -> jwt.dentroDeLaSesionMaxima(s.inicio()))
                .orElseThrow(this::sesionVencida);
        Usuario u = usuarios.findById(sesion.usuarioId()).orElseThrow(this::sesionVencida);
        return new TokenResponse(jwt.renovarAcceso(u, sesion.inicio()), "Bearer", UsuarioResponse.desde(u));
    }

    private ApiException sesionVencida() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "La sesión venció. Vuelve a iniciar sesión.");
    }
}
