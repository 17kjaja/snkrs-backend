package cl.duoc.snkrs.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import cl.duoc.snkrs.dto.Dtos.BoletaRequest;
import cl.duoc.snkrs.dto.Dtos.ItemRequest;
import cl.duoc.snkrs.exception.ApiException;
import cl.duoc.snkrs.model.Boleta;
import cl.duoc.snkrs.model.DetalleBoleta;
import cl.duoc.snkrs.model.EstadoBoleta;
import cl.duoc.snkrs.model.Producto;
import cl.duoc.snkrs.model.Rol;
import cl.duoc.snkrs.model.Usuario;
import cl.duoc.snkrs.repository.BoletaRepository;
import cl.duoc.snkrs.repository.ProductoRepository;

@Service
public class BoletaService {

    private record Linea(Long productoId, String talla) {
    }

    private final BoletaRepository boletas;
    private final ProductoRepository productos;

    public BoletaService(BoletaRepository boletas, ProductoRepository productos) {
        this.boletas = boletas;
        this.productos = productos;
    }

    @Transactional(readOnly = true)
    public List<Boleta> listar() {
        return boletas.findAllByOrderByFechaDesc();
    }

    @Transactional(readOnly = true)
    public List<Boleta> listarPropias(Usuario usuario) {
        return boletas.findByUsuarioIdOrderByFechaDesc(usuario.getId());
    }

    @Transactional(readOnly = true)
    public Boleta obtener(Long id, Usuario usuario) {
        Boleta b = boletas.findById(id).orElseThrow(this::noEncontrada);
        boolean ajena = b.getUsuario() == null || !b.getUsuario().getId().equals(usuario.getId());
        if (usuario.getRol() == Rol.CLIENTE && ajena) {
            throw new ApiException(HttpStatus.FORBIDDEN, "No tienes permiso para ver esta boleta.");
        }
        return b;
    }

    @Transactional
    public Boleta crear(Usuario usuario, BoletaRequest r) {
        String direccion = r.direccion().trim();
        if (direccion.length() < 5) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "La dirección de envío debe tener al menos 5 caracteres.");
        }

        // Une las líneas repetidas (mismo modelo y talla) y cuenta los pares.
        Map<Linea, Integer> lineas = new LinkedHashMap<>();
        int unidades = 0;
        for (ItemRequest i : r.detalles()) {
            if (!ReglasTienda.TALLAS.contains(i.talla())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Hay un producto inválido en el carrito.");
            }
            lineas.merge(new Linea(i.productoId(), i.talla()), i.cantidad(), Integer::sum);
            unidades += i.cantidad();
        }
        if (unidades > ReglasTienda.MAX_CARRITO) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Solo puedes llevar " + ReglasTienda.MAX_CARRITO + " pares por compra.");
        }

        // Se bloquean las filas de los productos para que dos compras a la vez no vendan el mismo par.
        Set<Long> ids = new TreeSet<>();
        for (Linea l : lineas.keySet()) {
            ids.add(l.productoId());
        }
        Map<Long, Producto> porId = productos.bloquearPorIds(ids).stream()
                .collect(Collectors.toMap(Producto::getId, Function.identity()));

        Map<Long, Integer> porProducto = new HashMap<>();
        for (Map.Entry<Linea, Integer> e : lineas.entrySet()) {
            Producto p = porId.get(e.getKey().productoId());
            if (p == null || !p.isActivo()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Esta zapatilla ya no está disponible.");
            }
            if (!p.getTallas().contains(e.getKey().talla())) {
                throw new ApiException(HttpStatus.BAD_REQUEST,
                        "La talla " + e.getKey().talla() + " no está disponible para " + p.getNombre() + ".");
            }
            porProducto.merge(p.getId(), e.getValue(), Integer::sum);
        }
        for (Map.Entry<Long, Integer> e : porProducto.entrySet()) {
            Producto p = porId.get(e.getKey());
            if (e.getValue() > p.getStock()) {
                throw new ApiException(HttpStatus.CONFLICT, "No hay stock suficiente de " + p.getNombre() + ".");
            }
        }

        Boleta boleta = new Boleta();
        boleta.setUsuario(usuario);
        boleta.setUsuarioNombre(usuario.getNombre());
        boleta.setDireccion(direccion);
        boleta.setEstado(EstadoBoleta.PAGADO);
        boleta.setFecha(Instant.now());

        // El total sale de los precios de la base de datos, nunca de lo que envía el cliente.
        BigDecimal total = BigDecimal.ZERO;
        for (Map.Entry<Linea, Integer> e : lineas.entrySet()) {
            Producto p = porId.get(e.getKey().productoId());
            DetalleBoleta d = new DetalleBoleta();
            d.setProducto(p);
            d.setNombre(p.getNombre());
            d.setMarca(p.getCategoria().getNombre());
            d.setTalla(e.getKey().talla());
            d.setCantidad(e.getValue());
            d.setPrecio(p.getPrecio());
            boleta.agregarDetalle(d);
            total = total.add(p.getPrecio().multiply(BigDecimal.valueOf(e.getValue())));
        }
        boleta.setTotal(total);

        for (Map.Entry<Long, Integer> e : porProducto.entrySet()) {
            Producto p = porId.get(e.getKey());
            p.setStock(p.getStock() - e.getValue());
        }
        return boletas.save(boleta);
    }

    @Transactional
    public Boleta cambiarEstado(Long id, String estadoTexto) {
        EstadoBoleta nuevo = EstadoBoleta.desde(estadoTexto);
        Boleta boleta = boletas.buscarParaActualizar(id).orElseThrow(this::noEncontrada);
        if (boleta.getEstado() == EstadoBoleta.CANCELADO) {
            throw new ApiException(HttpStatus.CONFLICT, "Una boleta cancelada no se puede modificar.");
        }

        // Al cancelar, el stock vuelve a la tienda.
        if (nuevo == EstadoBoleta.CANCELADO) {
            Set<Long> ids = new TreeSet<>();
            for (DetalleBoleta d : boleta.getDetalles()) {
                if (d.getProducto() != null) {
                    ids.add(d.getProducto().getId());
                }
            }
            if (!ids.isEmpty()) {
                Map<Long, Producto> porId = productos.bloquearPorIds(ids).stream()
                        .collect(Collectors.toMap(Producto::getId, Function.identity()));
                for (DetalleBoleta d : boleta.getDetalles()) {
                    if (d.getProducto() == null) {
                        continue;
                    }
                    Producto p = porId.get(d.getProducto().getId());
                    if (p != null) {
                        p.setStock(p.getStock() + d.getCantidad());
                    }
                }
            }
        }
        boleta.setEstado(nuevo);
        return boletas.save(boleta);
    }

    private ApiException noEncontrada() {
        return new ApiException(HttpStatus.NOT_FOUND, "Boleta no encontrada.");
    }
}
