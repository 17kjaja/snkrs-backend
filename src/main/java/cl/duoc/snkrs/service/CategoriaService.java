package cl.duoc.snkrs.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.snkrs.exception.ApiException;
import cl.duoc.snkrs.model.Categoria;
import cl.duoc.snkrs.repository.CategoriaRepository;
import cl.duoc.snkrs.repository.ProductoRepository;

@Service
public class CategoriaService {

    private final CategoriaRepository categorias;
    private final ProductoRepository productos;

    public CategoriaService(CategoriaRepository categorias, ProductoRepository productos) {
        this.categorias = categorias;
        this.productos = productos;
    }

    @Transactional(readOnly = true)
    public List<Categoria> listar() {
        return categorias.findAllByOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public Categoria obtener(Long id) {
        return categorias.findById(id).orElseThrow(this::noEncontrada);
    }

    @Transactional
    public Categoria crear(String nombre) {
        String limpio = nombre.trim();
        if (categorias.existsByNombreIgnoreCase(limpio)) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe esa categoría.");
        }
        return categorias.save(new Categoria(limpio));
    }

    @Transactional
    public Categoria actualizar(Long id, String nombre) {
        Categoria c = categorias.findById(id).orElseThrow(this::noEncontrada);
        String limpio = nombre.trim();
        boolean repetida = categorias.findByNombreIgnoreCase(limpio).filter(o -> !o.getId().equals(id)).isPresent();
        if (repetida) {
            throw new ApiException(HttpStatus.CONFLICT, "Ya existe esa categoría.");
        }
        c.setNombre(limpio);
        return categorias.save(c);
    }

    @Transactional
    public void eliminar(Long id) {
        if (!categorias.existsById(id)) {
            throw noEncontrada();
        }
        if (productos.existsByCategoriaId(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "No puedes eliminar una categoría que tiene productos.");
        }
        categorias.deleteById(id);
    }

    private ApiException noEncontrada() {
        return new ApiException(HttpStatus.NOT_FOUND, "Categoría no encontrada.");
    }
}
