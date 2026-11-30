package cl.duoc.snkrs.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import cl.duoc.snkrs.dto.Dtos.IngresoRequest;
import cl.duoc.snkrs.dto.Dtos.RegistroRequest;
import cl.duoc.snkrs.dto.Dtos.TokenResponse;
import cl.duoc.snkrs.exception.ApiException;
import cl.duoc.snkrs.model.Rol;
import cl.duoc.snkrs.model.Usuario;
import cl.duoc.snkrs.repository.UsuarioRepository;
import cl.duoc.snkrs.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarios;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtService jwt = new JwtService("clave-de-prueba-con-mas-de-treinta-y-dos-caracteres", 5, 8);
    private AuthService auth;

    @BeforeEach
    void preparar() {
        auth = new AuthService(usuarios, encoder, jwt);
    }

    private Usuario usuarioGuardado() {
        Usuario u = new Usuario();
        u.setId(1L);
        u.setNombre("Ana Prueba");
        u.setEmail("ana@test.cl");
        u.setClave(encoder.encode("123456"));
        u.setRol(Rol.CLIENTE);
        return u;
    }

    @Test
    void registrarCreaUnClienteConLaClaveEncriptada() {
        when(usuarios.existsByEmail("ana@test.cl")).thenReturn(false);
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        TokenResponse r = auth.registrar(new RegistroRequest(" Ana Prueba ", "Ana@Test.cl", "123456"));

        assertEquals(Rol.CLIENTE, r.usuario().rol());
        assertEquals("ana@test.cl", r.usuario().email());
        assertEquals("Ana Prueba", r.usuario().nombre());
        assertFalse(r.token().isBlank());
        assertEquals("Bearer", r.tipo());

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios).save(guardado.capture());
        assertNotEquals("123456", guardado.getValue().getClave());
        assertTrue(encoder.matches("123456", guardado.getValue().getClave()));
    }

    @Test
    void registrarConUnCorreoYaUsadoDaConflicto() {
        when(usuarios.existsByEmail("ana@test.cl")).thenReturn(true);

        ApiException e = assertThrows(ApiException.class,
                () -> auth.registrar(new RegistroRequest("Ana Prueba", "ana@test.cl", "123456")));

        assertEquals(HttpStatus.CONFLICT, e.getEstado());
        verify(usuarios, never()).save(any(Usuario.class));
    }

    @Test
    void ingresarConLosDatosCorrectosEntregaTokens() {
        when(usuarios.findByEmail("ana@test.cl")).thenReturn(Optional.of(usuarioGuardado()));

        TokenResponse r = auth.ingresar(new IngresoRequest("ANA@test.cl", "123456"));

        assertEquals(Optional.of(1L), jwt.idDeAcceso(r.token()));
    }

    @Test
    void ingresarConUnaClaveIncorrectaDaNoAutorizado() {
        when(usuarios.findByEmail("ana@test.cl")).thenReturn(Optional.of(usuarioGuardado()));

        ApiException e = assertThrows(ApiException.class,
                () -> auth.ingresar(new IngresoRequest("ana@test.cl", "otra-clave")));

        assertEquals(HttpStatus.UNAUTHORIZED, e.getEstado());
    }

    @Test
    void ingresarConUnCorreoInexistenteDaNoAutorizado() {
        when(usuarios.findByEmail("nadie@test.cl")).thenReturn(Optional.empty());

        ApiException e = assertThrows(ApiException.class,
                () -> auth.ingresar(new IngresoRequest("nadie@test.cl", "123456")));

        assertEquals(HttpStatus.UNAUTHORIZED, e.getEstado());
    }

    @Test
    void renovarConUnTokenVigenteEntregaUnoNuevo() {
        Usuario u = usuarioGuardado();
        when(usuarios.findById(1L)).thenReturn(Optional.of(u));

        TokenResponse r = auth.renovar(jwt.crearAcceso(u));

        assertEquals(Optional.of(1L), jwt.idDeAcceso(r.token()));
        assertEquals("Bearer", r.tipo());
    }

    @Test
    void renovarConUnTokenInvalidoSeRechaza() {
        ApiException e = assertThrows(ApiException.class, () -> auth.renovar("no-es-un-token"));

        assertEquals(HttpStatus.UNAUTHORIZED, e.getEstado());
    }

    @Test
    void renovarUnaSesionQueSuperoLaDuracionMaximaSeRechaza() {
        String tokenDeUnaSesionAntigua = jwt.renovarAcceso(usuarioGuardado(), System.currentTimeMillis() - 9 * 3_600_000L);

        ApiException e = assertThrows(ApiException.class, () -> auth.renovar(tokenDeUnaSesionAntigua));

        assertEquals(HttpStatus.UNAUTHORIZED, e.getEstado());
    }

    @Test
    void renovarSiLaCuentaYaNoExisteSeRechaza() {
        Usuario u = usuarioGuardado();
        when(usuarios.findById(1L)).thenReturn(Optional.empty());

        ApiException e = assertThrows(ApiException.class, () -> auth.renovar(jwt.crearAcceso(u)));

        assertEquals(HttpStatus.UNAUTHORIZED, e.getEstado());
    }
}
