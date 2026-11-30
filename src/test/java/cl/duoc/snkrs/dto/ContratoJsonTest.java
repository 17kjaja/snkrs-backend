package cl.duoc.snkrs.dto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import cl.duoc.snkrs.dto.Dtos.BoletaRequest;
import cl.duoc.snkrs.dto.Dtos.BoletaResponse;
import cl.duoc.snkrs.dto.Dtos.IngresoRequest;
import cl.duoc.snkrs.dto.Dtos.ProductoResponse;
import cl.duoc.snkrs.dto.Dtos.RegistroRequest;
import cl.duoc.snkrs.dto.Dtos.UsuarioResponse;
import cl.duoc.snkrs.model.Boleta;
import cl.duoc.snkrs.model.Categoria;
import cl.duoc.snkrs.model.DetalleBoleta;
import cl.duoc.snkrs.model.Producto;
import cl.duoc.snkrs.model.Rol;
import cl.duoc.snkrs.model.Usuario;

// Comprueba que el JSON que entra y sale coincide con docs/CONTRATO_API.md del frontend.
class ContratoJsonTest {

    private final ObjectMapper json = new ObjectMapper().findAndRegisterModules();

    private Usuario usuario() {
        Usuario u = new Usuario();
        u.setId(3L);
        u.setNombre("Ana Prueba");
        u.setEmail("ana@test.cl");
        u.setRol(Rol.CLIENTE);
        return u;
    }

    private Producto producto() {
        Categoria c = new Categoria("Jordan");
        c.setId(2L);
        Producto p = new Producto();
        p.setId(5L);
        p.setNombre("Jordan Sneak");
        p.setCategoria(c);
        p.setPrecio(new BigDecimal("140"));
        p.setStock(10);
        p.setTallas(new ArrayList<>(List.of("7", "8")));
        p.setActivo(true);
        return p;
    }

    @Test
    void elLoginAceptaPasswordYTambienClave() throws Exception {
        IngresoRequest conPassword = json.readValue("{\"email\":\"a@b.cl\",\"password\":\"123456\"}", IngresoRequest.class);
        IngresoRequest conClave = json.readValue("{\"email\":\"a@b.cl\",\"clave\":\"123456\"}", IngresoRequest.class);

        assertEquals("123456", conPassword.password());
        assertEquals("123456", conClave.password());
    }

    @Test
    void elRegistroAceptaPassword() throws Exception {
        RegistroRequest r = json.readValue(
                "{\"nombre\":\"Ana Prueba\",\"email\":\"a@b.cl\",\"password\":\"123456\"}", RegistroRequest.class);

        assertEquals("123456", r.password());
    }

    @Test
    void laCompraLlegaConLaListaDetalles() throws Exception {
        BoletaRequest r = json.readValue(
                "{\"direccion\":\"Av. Siempre Viva 742\",\"detalles\":[{\"productoId\":5,\"cantidad\":2,\"talla\":\"8\"}]}",
                BoletaRequest.class);

        assertEquals(1, r.detalles().size());
        assertEquals(5L, r.detalles().get(0).productoId());
        assertEquals(2, r.detalles().get(0).cantidad());
        assertEquals("8", r.detalles().get(0).talla());
    }

    @Test
    void elRolSaleEnMayusculas() {
        JsonNode n = json.valueToTree(UsuarioResponse.desde(usuario()));

        assertEquals("CLIENTE", n.get("rol").asText());
        assertFalse(n.has("clave"));
        assertFalse(n.has("password"));
    }

    @Test
    void elProductoSaleConSuCategoriaComoObjeto() {
        JsonNode n = json.valueToTree(ProductoResponse.desde(producto()));

        assertEquals(2, n.get("categoria").get("id").asInt());
        assertEquals("Jordan", n.get("categoria").get("nombre").asText());
        assertTrue(n.get("tallas").isArray());
        assertTrue(n.get("activo").asBoolean());
    }

    @Test
    void laBoletaSaleConUsuarioYDetallesComoPideElContrato() {
        Boleta b = new Boleta();
        b.setId(1L);
        b.setUsuario(usuario());
        b.setUsuarioNombre("Ana Prueba");
        b.setDireccion("Av. Siempre Viva 742");
        b.setTotal(new BigDecimal("280"));
        DetalleBoleta d = new DetalleBoleta();
        d.setProducto(producto());
        d.setNombre("Jordan Sneak");
        d.setMarca("Jordan");
        d.setTalla("8");
        d.setCantidad(2);
        d.setPrecio(new BigDecimal("140"));
        b.agregarDetalle(d);

        JsonNode n = json.valueToTree(BoletaResponse.desde(b));

        assertEquals("BOL-0001", n.get("codigo").asText());
        assertEquals("Pagado", n.get("estado").asText());
        assertEquals(3, n.get("usuario").get("id").asInt());
        assertEquals("ana@test.cl", n.get("usuario").get("email").asText());
        JsonNode linea = n.get("detalles").get(0);
        assertEquals("Jordan Sneak", linea.get("nombreProducto").asText());
        assertEquals("Jordan", linea.get("categoria").asText());
        assertEquals(140, linea.get("precioUnitario").asInt());
        assertEquals(5, linea.get("productoId").asInt());
    }

    @Test
    void siLaCuentaSeEliminoLaBoletaConservaElNombreDelCliente() {
        Boleta b = new Boleta();
        b.setId(2L);
        b.setUsuario(null);
        b.setUsuarioNombre("Ana Prueba");
        b.setDireccion("Av. Siempre Viva 742");
        b.setTotal(new BigDecimal("140"));

        JsonNode n = json.valueToTree(BoletaResponse.desde(b));

        assertEquals("Ana Prueba", n.get("usuario").get("nombre").asText());
        assertTrue(n.get("usuario").get("id").isNull());
    }
}
