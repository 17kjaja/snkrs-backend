package cl.duoc.snkrs.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import cl.duoc.snkrs.dto.Dtos.BoletaRequest;
import cl.duoc.snkrs.dto.Dtos.ItemRequest;
import cl.duoc.snkrs.exception.ApiException;
import cl.duoc.snkrs.model.Boleta;
import cl.duoc.snkrs.model.Categoria;
import cl.duoc.snkrs.model.DetalleBoleta;
import cl.duoc.snkrs.model.EstadoBoleta;
import cl.duoc.snkrs.model.Producto;
import cl.duoc.snkrs.model.Rol;
import cl.duoc.snkrs.model.Usuario;
import cl.duoc.snkrs.repository.BoletaRepository;
import cl.duoc.snkrs.repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class BoletaServiceTest {

    @Mock
    private BoletaRepository boletas;

    @Mock
    private ProductoRepository productos;

    private BoletaService servicio;
    private Usuario cliente;

    @BeforeEach
    void preparar() {
        servicio = new BoletaService(boletas, productos);
        cliente = usuario(10L, Rol.CLIENTE);
    }

    private Usuario usuario(Long id, Rol rol) {
        Usuario u = new Usuario();
        u.setId(id);
        u.setNombre("Ana Prueba");
        u.setRol(rol);
        return u;
    }

    private Producto producto(Long id, String nombre, String precio, int stock, boolean activo, String... tallas) {
        Categoria categoria = new Categoria("Jordan");
        categoria.setId(1L);
        Producto p = new Producto();
        p.setId(id);
        p.setNombre(nombre);
        p.setCategoria(categoria);
        p.setPrecio(new BigDecimal(precio));
        p.setStock(stock);
        p.setActivo(activo);
        p.setTallas(new ArrayList<>(List.of(tallas)));
        return p;
    }

    private BoletaRequest pedido(ItemRequest... items) {
        return new BoletaRequest("Av. Siempre Viva 742", List.of(items));
    }

    private Boleta boletaConDetalle(Producto p, int cantidad, EstadoBoleta estado) {
        Boleta b = new Boleta();
        b.setId(1L);
        b.setEstado(estado);
        b.setUsuario(cliente);
        DetalleBoleta d = new DetalleBoleta();
        d.setProducto(p);
        d.setNombre(p.getNombre());
        d.setCantidad(cantidad);
        b.agregarDetalle(d);
        return b;
    }

    // ---------- Crear boleta ----------

    @Test
    void crearDescuentaElStockYCalculaElTotalConLosPreciosDeLaBase() {
        Producto p1 = producto(1L, "Jordan Sneak", "140", 10, true, "7", "8", "9");
        Producto p3 = producto(3L, "Karl Lagerfeld Sneak", "160", 6, true, "7", "8", "9");
        when(productos.bloquearPorIds(anyCollection())).thenReturn(List.of(p1, p3));
        when(boletas.save(any(Boleta.class))).thenAnswer(inv -> inv.getArgument(0));

        Boleta b = servicio.crear(cliente, pedido(new ItemRequest(1L, "8", 2), new ItemRequest(3L, "9", 1)));

        assertEquals(0, new BigDecimal("440").compareTo(b.getTotal()));
        assertEquals(8, p1.getStock());
        assertEquals(5, p3.getStock());
        assertEquals(EstadoBoleta.PAGADO, b.getEstado());
        assertEquals(2, b.getDetalles().size());
        assertEquals("Jordan", b.getDetalles().get(0).getMarca());
        assertSame(cliente, b.getUsuario());
    }

    @Test
    void crearUneLasLineasRepetidasDelMismoModeloYTalla() {
        Producto p1 = producto(1L, "Jordan Sneak", "140", 10, true, "8");
        when(productos.bloquearPorIds(anyCollection())).thenReturn(List.of(p1));
        when(boletas.save(any(Boleta.class))).thenAnswer(inv -> inv.getArgument(0));

        Boleta b = servicio.crear(cliente, pedido(new ItemRequest(1L, "8", 1), new ItemRequest(1L, "8", 1)));

        assertEquals(1, b.getDetalles().size());
        assertEquals(2, b.getDetalles().get(0).getCantidad());
        assertEquals(8, p1.getStock());
    }

    @Test
    void crearRechazaMasDeCuatroPares() {
        ApiException e = assertThrows(ApiException.class,
                () -> servicio.crear(cliente, pedido(new ItemRequest(1L, "8", 5))));

        assertEquals(HttpStatus.BAD_REQUEST, e.getEstado());
        verifyNoInteractions(productos);
    }

    @Test
    void crearRechazaUnaTallaInvalida() {
        ApiException e = assertThrows(ApiException.class,
                () -> servicio.crear(cliente, pedido(new ItemRequest(1L, "99", 1))));

        assertEquals(HttpStatus.BAD_REQUEST, e.getEstado());
        verifyNoInteractions(productos);
    }

    @Test
    void crearRechazaSiNoHayStockSuficiente() {
        Producto p1 = producto(1L, "Jordan Sneak", "140", 1, true, "8");
        when(productos.bloquearPorIds(anyCollection())).thenReturn(List.of(p1));

        ApiException e = assertThrows(ApiException.class,
                () -> servicio.crear(cliente, pedido(new ItemRequest(1L, "8", 2))));

        assertEquals(HttpStatus.CONFLICT, e.getEstado());
        assertEquals(1, p1.getStock());
        verify(boletas, never()).save(any(Boleta.class));
    }

    @Test
    void crearRechazaUnProductoOculto() {
        Producto p1 = producto(1L, "Jordan Sneak", "140", 10, false, "8");
        when(productos.bloquearPorIds(anyCollection())).thenReturn(List.of(p1));

        ApiException e = assertThrows(ApiException.class,
                () -> servicio.crear(cliente, pedido(new ItemRequest(1L, "8", 1))));

        assertEquals(HttpStatus.BAD_REQUEST, e.getEstado());
        assertEquals(10, p1.getStock());
    }

    @Test
    void crearRechazaUnProductoQueNoExiste() {
        when(productos.bloquearPorIds(anyCollection())).thenReturn(List.of());

        ApiException e = assertThrows(ApiException.class,
                () -> servicio.crear(cliente, pedido(new ItemRequest(99L, "8", 1))));

        assertEquals(HttpStatus.BAD_REQUEST, e.getEstado());
    }

    @Test
    void crearRechazaUnaTallaQueElProductoNoTiene() {
        Producto p1 = producto(1L, "Jordan Sneak", "140", 10, true, "7");
        when(productos.bloquearPorIds(anyCollection())).thenReturn(List.of(p1));

        ApiException e = assertThrows(ApiException.class,
                () -> servicio.crear(cliente, pedido(new ItemRequest(1L, "8", 1))));

        assertEquals(HttpStatus.BAD_REQUEST, e.getEstado());
        assertEquals(10, p1.getStock());
    }

    // ---------- Cambiar estado ----------

    @Test
    void cancelarUnaBoletaDevuelveElStock() {
        Producto p1 = producto(1L, "Jordan Sneak", "140", 8, true, "8");
        Boleta b = boletaConDetalle(p1, 2, EstadoBoleta.PAGADO);
        when(boletas.buscarParaActualizar(1L)).thenReturn(Optional.of(b));
        when(productos.bloquearPorIds(anyCollection())).thenReturn(List.of(p1));
        when(boletas.save(any(Boleta.class))).thenAnswer(inv -> inv.getArgument(0));

        Boleta resultado = servicio.cambiarEstado(1L, "Cancelado");

        assertEquals(EstadoBoleta.CANCELADO, resultado.getEstado());
        assertEquals(10, p1.getStock());
    }

    @Test
    void unaBoletaCanceladaNoSePuedeModificar() {
        Producto p1 = producto(1L, "Jordan Sneak", "140", 10, true, "8");
        Boleta b = boletaConDetalle(p1, 2, EstadoBoleta.CANCELADO);
        when(boletas.buscarParaActualizar(1L)).thenReturn(Optional.of(b));

        ApiException e = assertThrows(ApiException.class, () -> servicio.cambiarEstado(1L, "Entregado"));

        assertEquals(HttpStatus.CONFLICT, e.getEstado());
        verify(boletas, never()).save(any(Boleta.class));
    }

    @Test
    void cambiarAUnEstadoNormalNoTocaElStock() {
        Producto p1 = producto(1L, "Jordan Sneak", "140", 8, true, "8");
        Boleta b = boletaConDetalle(p1, 2, EstadoBoleta.PAGADO);
        when(boletas.buscarParaActualizar(1L)).thenReturn(Optional.of(b));
        when(boletas.save(any(Boleta.class))).thenAnswer(inv -> inv.getArgument(0));

        Boleta resultado = servicio.cambiarEstado(1L, "Enviado");

        assertEquals(EstadoBoleta.ENVIADO, resultado.getEstado());
        assertEquals(8, p1.getStock());
        verifyNoInteractions(productos);
    }

    @Test
    void unEstadoInexistenteSeRechaza() {
        ApiException e = assertThrows(ApiException.class, () -> servicio.cambiarEstado(1L, "Perdido"));

        assertEquals(HttpStatus.BAD_REQUEST, e.getEstado());
        verifyNoInteractions(boletas);
    }

    // ---------- Consultar boletas ----------

    @Test
    void unClienteNoPuedeVerLaBoletaDeOtroUsuario() {
        Boleta ajena = new Boleta();
        ajena.setId(1L);
        ajena.setUsuario(usuario(99L, Rol.CLIENTE));
        when(boletas.findById(1L)).thenReturn(Optional.of(ajena));

        ApiException e = assertThrows(ApiException.class, () -> servicio.obtener(1L, cliente));

        assertEquals(HttpStatus.FORBIDDEN, e.getEstado());
    }

    @Test
    void unVendedorPuedeVerCualquierBoleta() {
        Boleta ajena = new Boleta();
        ajena.setId(1L);
        ajena.setUsuario(usuario(99L, Rol.CLIENTE));
        when(boletas.findById(1L)).thenReturn(Optional.of(ajena));

        Boleta resultado = servicio.obtener(1L, usuario(20L, Rol.VENDEDOR));

        assertSame(ajena, resultado);
    }

    @Test
    void listarEntregaTodasLasBoletas() {
        when(boletas.findAllByOrderByFechaDesc()).thenReturn(List.of());

        servicio.listar();

        verify(boletas).findAllByOrderByFechaDesc();
    }

    @Test
    void listarPropiasEntregaSoloLasBoletasDelUsuario() {
        when(boletas.findByUsuarioIdOrderByFechaDesc(10L)).thenReturn(List.of());

        servicio.listarPropias(cliente);

        verify(boletas).findByUsuarioIdOrderByFechaDesc(10L);
    }
}
