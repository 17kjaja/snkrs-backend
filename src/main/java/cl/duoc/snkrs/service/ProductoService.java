package cl.duoc.snkrs.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.snkrs.dto.Dtos.ProductoRequest;
import cl.duoc.snkrs.exception.ApiException;
import cl.duoc.snkrs.model.Categoria;
import cl.duoc.snkrs.model.Producto;
import cl.duoc.snkrs.repository.CategoriaRepository;
import cl.duoc.snkrs.repository.DetalleBoletaRepository;
import cl.duoc.snkrs.repository.ProductoRepository;

@Service
public class ProductoService {

    private final ProductoRepository productos;
    private final CategoriaRepository categorias;
    private final DetalleBoletaRepository detalles;

    public ProductoService(ProductoRepository productos, CategoriaRepository categorias, DetalleBoletaRepository detalles) {
        this.productos = productos;
        this.categorias = categorias;
        this.detalles = detalles;
    }

    @Transactional(readOnly = true)
    public List<Producto> listar(boolean verOcultos) {
        return verOcultos ? productos.findAllByOrderByIdAsc() : productos.findByActivoTrueOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public Producto obtener(Long id, boolean verOcultos) {
        Producto p = productos.findById(id).orElseThrow(this::noEncontrado);
        if (!p.isActivo() && !verOcultos) {
            throw noEncontrado();
        }
        return p;
    }

    @Transactional
    public Producto crear(ProductoRequest r) {
        Producto p = new Producto();
        aplicar(p, r);
        return productos.save(p);
    }

    @Transactional
    public Producto actualizar(Long id, ProductoRequest r) {
        Producto p = productos.findById(id).orElseThrow(this::noEncontrado);
        aplicar(p, r);
        return productos.save(p);
    }

    @Transactional
    public Producto alternarActivo(Long id) {
        Producto p = productos.findById(id).orElseThrow(this::noEncontrado);
        p.setActivo(!p.isActivo());
        return productos.save(p);
    }

    @Transactional
    public void eliminar(Long id) {
        if (!productos.existsById(id)) {
            throw noEncontrado();
        }
        if (detalles.existsByProductoId(id)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "No se puede eliminar: el producto ya tiene ventas. Ocúltalo de la tienda en su lugar.");
        }
        productos.deleteById(id);
    }

    private void aplicar(Producto p, ProductoRequest r) {
        List<String> tallas = new ArrayList<>();
        for (String t : ReglasTienda.TALLAS) {
            if (r.tallas().contains(t)) {
                tallas.add(t);
            }
        }
        if (tallas.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Elige al menos una talla.");
        }
        p.setCategoria(resolverCategoria(r));
        p.setNombre(r.nombre().trim());
        p.setPrecio(r.precio());
        p.setStock(r.stock());
        p.setImagen(r.imagen() == null ? "" : r.imagen().trim());
        p.setColor(r.color() == null || r.color().isBlank() ? "#2B2650" : r.color());
        p.setAcento(r.acento() == null || r.acento().isBlank() ? "#FFFFFF" : r.acento());
        p.setDescripcion(r.descripcion() == null ? "" : r.descripcion().trim());
        p.setTallas(tallas);
        p.setDestacado(Boolean.TRUE.equals(r.destacado()));
        p.setActivo(r.activo() == null || r.activo());
    }

    private Categoria resolverCategoria(ProductoRequest r) {
        if (r.categoriaId() != null) {
            return categorias.findById(r.categoriaId())
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "La categoría no existe."));
        }
        if (r.marca() == null || r.marca().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Indica la marca.");
        }
        String marca = r.marca().trim();
        return categorias.findByNombreIgnoreCase(marca).orElseGet(() -> categorias.save(new Categoria(marca)));
    }

    private ApiException noEncontrado() {
        return new ApiException(HttpStatus.NOT_FOUND, "Producto no encontrado.");
    }
}
