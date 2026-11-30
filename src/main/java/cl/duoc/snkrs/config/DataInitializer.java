package cl.duoc.snkrs.config;

import java.math.BigDecimal;
import java.util.ArrayList;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import cl.duoc.snkrs.model.Categoria;
import cl.duoc.snkrs.model.Producto;
import cl.duoc.snkrs.model.Rol;
import cl.duoc.snkrs.model.Usuario;
import cl.duoc.snkrs.repository.CategoriaRepository;
import cl.duoc.snkrs.repository.ProductoRepository;
import cl.duoc.snkrs.repository.UsuarioRepository;
import cl.duoc.snkrs.service.ReglasTienda;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarios;
    private final CategoriaRepository categorias;
    private final ProductoRepository productos;
    private final PasswordEncoder encoder;
    private final String adminEmail;
    private final String adminClave;
    private final String vendedorEmail;
    private final String vendedorClave;

    public DataInitializer(
            UsuarioRepository usuarios, CategoriaRepository categorias, ProductoRepository productos,
            PasswordEncoder encoder,
            @Value("${app.semilla.admin-email}") String adminEmail,
            @Value("${app.semilla.admin-clave}") String adminClave,
            @Value("${app.semilla.vendedor-email}") String vendedorEmail,
            @Value("${app.semilla.vendedor-clave}") String vendedorClave) {
        this.usuarios = usuarios;
        this.categorias = categorias;
        this.productos = productos;
        this.encoder = encoder;
        this.adminEmail = adminEmail;
        this.adminClave = adminClave;
        this.vendedorEmail = vendedorEmail;
        this.vendedorClave = vendedorClave;
    }

    @Override
    public void run(String... args) {
        crearUsuario("Administrador", adminEmail, adminClave, Rol.ADMIN);
        crearUsuario("Vendedor", vendedorEmail, vendedorClave, Rol.VENDEDOR);

        if (categorias.count() == 0) {
            Categoria jordan = categorias.save(new Categoria("Jordan"));
            Categoria kors = categorias.save(new Categoria("Michael Kors"));
            Categoria karl = categorias.save(new Categoria("Karl Lagerfeld"));

            crearProducto(jordan, "Jordan Sneak", 140, 10, true,
                    "https://cdnx.jumpseller.com/buon-gusto/image/78041471/thumb/1079/1079?1782061369",
                    "#D7263D", "#17133A", "Zapatilla urbana de caña baja, suela de goma y calce regular.");
            crearProducto(kors, "Michael Kors Sneak", 120, 8, true,
                    "https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQg_uHs6rwoQu9swCEFPJ2F9cAK82md6k0-8BR0SgbpbIJ0DlyCmW8Ufwsw&s=10",
                    "#C9A66B", "#17133A", "Diseño limpio con detalles dorados, pensada para el día a día.");
            crearProducto(karl, "Karl Lagerfeld Sneak", 160, 6, true,
                    "https://cdnx.jumpseller.com/buon-gusto/image/65473986/IMG_3424.jpeg?1752794441",
                    "#2B2650", "#FFFFFF", "Silueta oscura con contraste blanco. Se nota sin gritar.");
            crearProducto(jordan, "Jordan Court Low", 150, 7, true, "",
                    "#4429F2", "#FFFFFF", "Versión baja en azul eléctrico, liviana y cómoda para caminar.");
            crearProducto(kors, "Michael Kors Runner", 130, 9, false, "",
                    "#F2A7C3", "#17133A", "Corte deportivo en rosa suave con franja lateral.");
            crearProducto(karl, "Karl Lagerfeld Court", 175, 5, false, "",
                    "#F1EFFB", "#17133A", "Blanca, minimalista y fácil de combinar con todo.");
        }
    }

    private void crearUsuario(String nombre, String email, String clave, Rol rol) {
        String correo = email.trim().toLowerCase();
        if (usuarios.existsByEmail(correo)) {
            return;
        }
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setEmail(correo);
        u.setClave(encoder.encode(clave));
        u.setRol(rol);
        usuarios.save(u);
    }

    private void crearProducto(Categoria categoria, String nombre, int precio, int stock, boolean destacado,
            String imagen, String color, String acento, String descripcion) {
        Producto p = new Producto();
        p.setCategoria(categoria);
        p.setNombre(nombre);
        p.setPrecio(BigDecimal.valueOf(precio));
        p.setStock(stock);
        p.setDestacado(destacado);
        p.setActivo(true);
        p.setImagen(imagen);
        p.setColor(color);
        p.setAcento(acento);
        p.setDescripcion(descripcion);
        p.setTallas(new ArrayList<>(ReglasTienda.TALLAS));
        productos.save(p);
    }
}
