package cl.duoc.snkrs.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import cl.duoc.snkrs.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Component
public class JwtService {

    public record Sesion(Long usuarioId, long inicio) {
    }

    private final SecretKey clave;
    private final long accesoMs;
    private final long sesionMaximaMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secreto,
            @Value("${app.jwt.acceso-minutos}") long accesoMinutos,
            @Value("${app.jwt.sesion-maxima-horas}") long sesionMaximaHoras) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres.");
        }
        this.clave = Keys.hmacShaKeyFor(bytes);
        this.accesoMs = accesoMinutos * 60_000L;
        this.sesionMaximaMs = sesionMaximaHoras * 3_600_000L;
    }

    public String crearAcceso(Usuario usuario) {
        return crear(usuario, System.currentTimeMillis());
    }

    // Un token renovado conserva el instante en que se inició la sesión, así la renovación
    // no se puede repetir para siempre: pasada la duración máxima hay que volver a iniciar sesión.
    public String renovarAcceso(Usuario usuario, long inicio) {
        return crear(usuario, inicio);
    }

    public boolean dentroDeLaSesionMaxima(long inicio) {
        return System.currentTimeMillis() - inicio < sesionMaximaMs;
    }

    public Optional<Long> idDeAcceso(String token) {
        return leer(token).map(Sesion::usuarioId);
    }

    public Optional<Sesion> leer(String token) {
        try {
            Claims claims = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
            Object inicio = claims.get("inicio");
            if (!(inicio instanceof Number numero)) {
                return Optional.empty();
            }
            return Optional.of(new Sesion(Long.valueOf(claims.getSubject()), numero.longValue()));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private String crear(Usuario usuario, long inicio) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(String.valueOf(usuario.getId()))
                .claim("uid", usuario.getId())
                .claim("nombre", usuario.getNombre())
                .claim("email", usuario.getEmail())
                .claim("rol", usuario.getRol().name())
                .claim("inicio", inicio)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + accesoMs))
                .signWith(clave)
                .compact();
    }
}
