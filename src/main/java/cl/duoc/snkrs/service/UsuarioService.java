package cl.duoc.snkrs.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.snkrs.exception.ApiException;
import cl.duoc.snkrs.model.Rol;
import cl.duoc.snkrs.model.Usuario;
import cl.duoc.snkrs.repository.BoletaRepository;
import cl.duoc.snkrs.repository.UsuarioRepository;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarios;
    private final BoletaRepository boletas;

    public UsuarioService(UsuarioRepository usuarios, BoletaRepository boletas) {
        this.usuarios = usuarios;
        this.boletas = boletas;
    }

    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return usuarios.findAllByOrderByCreadoAsc();
    }

    @Transactional(readOnly = true)
    public Usuario obtener(Long id) {
        return usuarios.findById(id).orElseThrow(this::noEncontrado);
    }

    @Transactional
    public Usuario cambiarRol(Long id, String rolTexto) {
        Rol nuevo = Rol.desde(rolTexto);
        List<Usuario> admins = usuarios.bloquearPorRol(Rol.ADMIN);
        Usuario objetivo = usuarios.findById(id).orElseThrow(this::noEncontrado);
        if (objetivo.getRol() == Rol.ADMIN && nuevo != Rol.ADMIN && admins.size() <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "Debe quedar al menos un administrador.");
        }
        objetivo.setRol(nuevo);
        return usuarios.save(objetivo);
    }

    @Transactional
    public void eliminar(Long id, Usuario actual) {
        if (actual != null && id.equals(actual.getId())) {
            throw new ApiException(HttpStatus.CONFLICT, "No puedes eliminar tu propia cuenta.");
        }
        List<Usuario> admins = usuarios.bloquearPorRol(Rol.ADMIN);
        Usuario objetivo = usuarios.findById(id).orElseThrow(this::noEncontrado);
        if (objetivo.getRol() == Rol.ADMIN && admins.size() <= 1) {
            throw new ApiException(HttpStatus.CONFLICT, "Debe quedar al menos un administrador.");
        }
        // Las boletas se conservan: pierden el vínculo con el usuario pero guardan su nombre.
        boletas.desvincularUsuario(id);
        usuarios.deleteById(id);
    }

    private ApiException noEncontrado() {
        return new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado.");
    }
}
