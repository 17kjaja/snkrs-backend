package cl.duoc.snkrs.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import cl.duoc.snkrs.exception.ApiException;
import cl.duoc.snkrs.model.Rol;
import cl.duoc.snkrs.model.Usuario;
import cl.duoc.snkrs.repository.BoletaRepository;
import cl.duoc.snkrs.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarios;

    @Mock
    private BoletaRepository boletas;

    private UsuarioService servicio;

    @BeforeEach
    void preparar() {
        servicio = new UsuarioService(usuarios, boletas);
    }

    private Usuario usuario(Long id, Rol rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre("Usuario " + id);
        u.setRol(rol);
        return u;
    }

    @Test
    void noSePuedeQuitarElRolAlUltimoAdministrador() {
        Usuario admin = usuario(1L, Rol.ADMIN);
        when(usuarios.bloquearPorRol(Rol.ADMIN)).thenReturn(List.of(admin));
        when(usuarios.findById(1L)).thenReturn(Optional.of(admin));

        ApiException e = assertThrows(ApiException.class, () -> servicio.cambiarRol(1L, "cliente"));

        assertEquals(HttpStatus.CONFLICT, e.getEstado());
        assertEquals(Rol.ADMIN, admin.getRol());
    }

    @Test
    void conDosAdministradoresUnoPuedePasarAVendedor() {
        Usuario a = usuario(1L, Rol.ADMIN);
        Usuario b = usuario(2L, Rol.ADMIN);
        when(usuarios.bloquearPorRol(Rol.ADMIN)).thenReturn(List.of(a, b));
        when(usuarios.findById(2L)).thenReturn(Optional.of(b));
        when(usuarios.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        Usuario resultado = servicio.cambiarRol(2L, "vendedor");

        assertEquals(Rol.VENDEDOR, resultado.getRol());
    }

    @Test
    void unRolInexistenteSeRechaza() {
        ApiException e = assertThrows(ApiException.class, () -> servicio.cambiarRol(1L, "dueño"));

        assertEquals(HttpStatus.BAD_REQUEST, e.getEstado());
        verifyNoInteractions(usuarios);
    }

    @Test
    void nadiePuedeEliminarSuPropiaCuenta() {
        Usuario actual = usuario(1L, Rol.ADMIN);

        ApiException e = assertThrows(ApiException.class, () -> servicio.eliminar(1L, actual));

        assertEquals(HttpStatus.CONFLICT, e.getEstado());
        verifyNoInteractions(usuarios, boletas);
    }

    @Test
    void noSePuedeEliminarAlUltimoAdministrador() {
        Usuario actual = usuario(1L, Rol.VENDEDOR);
        Usuario admin = usuario(2L, Rol.ADMIN);
        when(usuarios.bloquearPorRol(Rol.ADMIN)).thenReturn(List.of(admin));
        when(usuarios.findById(2L)).thenReturn(Optional.of(admin));

        ApiException e = assertThrows(ApiException.class, () -> servicio.eliminar(2L, actual));

        assertEquals(HttpStatus.CONFLICT, e.getEstado());
    }

    @Test
    void alEliminarUnUsuarioSusBoletasSeConservan() {
        Usuario actual = usuario(1L, Rol.ADMIN);
        Usuario cliente = usuario(5L, Rol.CLIENTE);
        when(usuarios.bloquearPorRol(Rol.ADMIN)).thenReturn(List.of(actual));
        when(usuarios.findById(5L)).thenReturn(Optional.of(cliente));

        servicio.eliminar(5L, actual);

        verify(boletas).desvincularUsuario(5L);
        verify(usuarios).deleteById(5L);
    }
}
