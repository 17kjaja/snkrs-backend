package cl.duoc.snkrs.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import cl.duoc.snkrs.model.Rol;
import cl.duoc.snkrs.model.Usuario;

class JwtServiceTest {

    private static final String SECRETO = "clave-de-prueba-con-mas-de-treinta-y-dos-caracteres";

    private Usuario usuario() {
        Usuario u = new Usuario();
        u.setId(7L);
        u.setNombre("Vera Vendedora");
        u.setEmail("vera@test.cl");
        u.setRol(Rol.VENDEDOR);
        return u;
    }

    @Test
    void elTokenEntregaElIdDelUsuario() {
        JwtService jwt = new JwtService(SECRETO, 5, 8);
        String token = jwt.crearAcceso(usuario());
        assertEquals(Optional.of(7L), jwt.idDeAcceso(token));
    }

    @Test
    void unTokenRenovadoConservaElInicioDeLaSesion() {
        JwtService jwt = new JwtService(SECRETO, 5, 8);
        JwtService.Sesion original = jwt.leer(jwt.crearAcceso(usuario())).orElseThrow();

        String renovado = jwt.renovarAcceso(usuario(), original.inicio());

        assertEquals(original.inicio(), jwt.leer(renovado).orElseThrow().inicio());
    }

    @Test
    void laSesionTieneUnaDuracionMaxima() {
        JwtService jwt = new JwtService(SECRETO, 5, 8);
        assertTrue(jwt.dentroDeLaSesionMaxima(System.currentTimeMillis()));
        assertFalse(jwt.dentroDeLaSesionMaxima(System.currentTimeMillis() - 9 * 3_600_000L));
    }

    @Test
    void unTokenAlteradoSeRechaza() {
        JwtService jwt = new JwtService(SECRETO, 5, 8);
        String token = jwt.crearAcceso(usuario());
        String alterado = token.substring(0, token.length() - 2) + (token.endsWith("AA") ? "BB" : "AA"); assertTrue(jwt.idDeAcceso(alterado).isEmpty());
    }

    @Test
    void unTokenVencidoSeRechaza() {
        JwtService jwt = new JwtService(SECRETO, -1, 8);
        String token = jwt.crearAcceso(usuario());
        assertTrue(jwt.idDeAcceso(token).isEmpty());
    }

    @Test
    void unTokenFirmadoConOtraClaveSeRechaza() {
        JwtService emisor = new JwtService("otra-clave-distinta-de-mas-de-treinta-y-dos-caracteres", 5, 8);
        JwtService receptor = new JwtService(SECRETO, 5, 8);
        assertTrue(receptor.idDeAcceso(emisor.crearAcceso(usuario())).isEmpty());
    }

    @Test
    void unTextoCualquieraNoEsUnToken() {
        JwtService jwt = new JwtService(SECRETO, 5, 8);
        assertTrue(jwt.idDeAcceso("esto-no-es-un-jwt").isEmpty());
    }

    @Test
    void unSecretoCortoNoSeAcepta() {
        assertThrows(IllegalStateException.class, () -> new JwtService("corto", 5, 8));
    }
}
