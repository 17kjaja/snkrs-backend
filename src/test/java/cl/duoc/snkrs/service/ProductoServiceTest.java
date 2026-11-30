package cl.duoc.snkrs.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import cl.duoc.snkrs.dto.Dtos.ProductoRequest;
import cl.duoc.snkrs.exception.ApiException;
import cl.duoc.snkrs.model.Categoria;
import cl.duoc.snkrs.model.Producto;
import cl.duoc.snkrs.repository.CategoriaRepository;
import cl.duoc.snkrs.repository.DetalleBoletaRepository;
import cl.duoc.snkrs.repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productos;

    @Mock
    private CategoriaRepository categorias;

    @Mock
    private DetalleBoletaRepository detalles;

    private ProductoService servicio;

    @BeforeEach
    void preparar() {
        servicio = new ProductoService(productos, categorias, detalles);
    }

    private Categoria categoria() {
        Categoria c = new Categoria("Jordan");
        c.setId(1L);
        return c;
    }

    private Producto producto(boolean activo) {
        Producto p = new Producto();
        p.setId(1L);
        p.setNombre("Jordan Sneak");
        p.setCategoria(categoria());
        p.setPrecio(new BigDecimal("140"));
        p.setStock(10);
        p.setActivo(activo);
        return p;
    }

    private ProductoRequest peticion(Long categoriaId, String marca, List<String> tallas) {
        return new ProductoRequest("Jordan Sneak", categoriaId, marca, new BigDecimal("140"), 10, "",
                null, null, null, tallas, null, null);
    }

    @Test
    void crearUsaLaCategoriaIndicadaYOrdenaLasTallas() {
        Categoria jordan = categoria();
        when(categorias.findById(1L)).thenReturn(Optional.of(jordan));
        when(productos.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        Producto p = servicio.crear(peticion(1L, null, List.of("9", "7")));

        assertSame(jordan, p.getCategoria());
        assertEquals(List.of("7", "9"), p.getTallas());
        assertEquals(10, p.getStock());
        assertEquals(true, p.isActivo());
    }

    @Test
    void crearSinCategoriaNiMarcaSeRechaza() {
        ApiException e = assertThrows(ApiException.class, () -> servicio.crear(peticion(null, null, List.of("8"))));

        assertEquals(HttpStatus.BAD_REQUEST, e.getEstado());
        verify(productos, never()).save(any(Producto.class));
    }

    @Test
    void crearConTallasQueNoExistenSeRechaza() {
        ApiException e = assertThrows(ApiException.class, () -> servicio.crear(peticion(1L, null, List.of("50"))));

        assertEquals(HttpStatus.BAD_REQUEST, e.getEstado());
    }

    @Test
    void unProductoOcultoNoSeVeEnLaTienda() {
        when(productos.findById(1L)).thenReturn(Optional.of(producto(false)));

        ApiException e = assertThrows(ApiException.class, () -> servicio.obtener(1L, false));

        assertEquals(HttpStatus.NOT_FOUND, e.getEstado());
    }

    @Test
    void elPersonalDeLaTiendaSiVeLosProductosOcultos() {
        Producto oculto = producto(false);
        when(productos.findById(1L)).thenReturn(Optional.of(oculto));

        assertSame(oculto, servicio.obtener(1L, true));
    }

    @Test
    void noSePuedeEliminarUnProductoConVentas() {
        when(productos.existsById(1L)).thenReturn(true);
        when(detalles.existsByProductoId(1L)).thenReturn(true);

        ApiException e = assertThrows(ApiException.class, () -> servicio.eliminar(1L));

        assertEquals(HttpStatus.CONFLICT, e.getEstado());
        verify(productos, never()).deleteById(1L);
    }

    @Test
    void unProductoSinVentasSeElimina() {
        when(productos.existsById(1L)).thenReturn(true);
        when(detalles.existsByProductoId(1L)).thenReturn(false);

        servicio.eliminar(1L);

        verify(productos).deleteById(1L);
    }

    @Test
    void alternarActivoOcultaYVuelveAMostrar() {
        Producto p = producto(true);
        when(productos.findById(1L)).thenReturn(Optional.of(p));
        when(productos.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals(false, servicio.alternarActivo(1L).isActivo());
        assertEquals(true, servicio.alternarActivo(1L).isActivo());
    }
}
