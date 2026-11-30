# Snkrs - Backend (Spring Boot)

API REST de la tienda Snkrs. Spring Boot 3, Spring Data JPA, PostgreSQL, Spring Security con JWT
y documentación en Swagger.

## Requisitos

- JDK 17 o superior
- Maven 3.9+ (o el que trae IntelliJ / VS Code)
- PostgreSQL

## Puesta en marcha

1. Crear la base de datos vacía:

   ```sql
   CREATE DATABASE snkrs;
   ```

2. Revisar los datos de conexión en `src/main/resources/application.properties`
   (o definirlos como variables de entorno: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`).

3. Levantar la API:

   ```bash
   mvn spring-boot:run
   ```

Las tablas se crean solas la primera vez (`ddl-auto=update`) y se cargan 3 categorías, 6 productos y
dos cuentas de prueba. En `docs/esquema.sql` está el modelo de datos como referencia.

- API: http://localhost:8080/api/v1
- Swagger: http://localhost:8080/swagger-ui.html

| Cuenta | Correo | Contraseña | Rol |
|---|---|---|---|
| Administrador | admin@snkrs.cl | Admin123 | admin |
| Vendedor | vendedor@snkrs.cl | Vendedor123 | vendedor |

Quien se registra desde la tienda queda como `cliente`. Cambiar las claves de prueba y `JWT_SECRET`
antes de publicar la API en cualquier servidor.

## Modelo de datos

`USUARIO` -> `BOLETA` -> `DETALLE_BOLETA` <- `PRODUCTO` <- `CATEGORIA` (la categoría hace de marca).
La boleta y su detalle guardan el nombre y el precio al momento de la compra, así el historial no cambia si
después se edita o elimina un producto o un usuario.

## Roles y permisos

| Recurso | Visitante | Cliente | Vendedor | Admin |
|---|---|---|---|---|
| Ver productos y categorías | si | si | si (incluye ocultos) | si (incluye ocultos) |
| Crear / editar / eliminar productos y categorías | no | no | no | si |
| Comprar (crear boleta) | no | si | no | si |
| Ver boletas | no | solo las suyas (`/boletas/mias`) | todas | todas |
| Cambiar estado de una boleta | no | no | no | si |
| Gestionar usuarios y roles | no | no | no | si |

La regla está en `SecurityConfig` y se valida de nuevo en los servicios (por ejemplo, un cliente no puede
ver la boleta de otro).

## Autenticación (JWT)

- `POST /auth/login` y `POST /auth/register` entregan `{ token, tipo, usuario }`. Los datos se envían como
  `{ email, password }` (el campo `clave` también se acepta).
- El token dura 30 minutos. El frontend lo envía en cada petición protegida: `Authorization: Bearer <token>`.
- `POST /auth/refresh` no lleva cuerpo: recibe el token vigente por la cabecera y entrega uno nuevo. El frontend lo
  llama poco antes de que venza, así la sesión se mantiene.
- La renovación tiene tope: el token conserva el instante en que se inició la sesión y, pasadas 8 horas, ya no se
  puede renovar y hay que volver a iniciar sesión. Un token robado no sirve para siempre.
- `GET /auth/yo` devuelve el usuario de la sesión.
- Cada petición vuelve a leer el usuario desde la base: si se le cambia el rol o se elimina la cuenta,
  el efecto es inmediato aunque el token no haya vencido.
- Los tokens van firmados (HS256). Los tiempos se cambian con `JWT_ACCESO_MINUTOS` y `JWT_SESION_MAXIMA_HORAS`.

## Endpoints

Todos bajo `/api/v1`.

| Método | Ruta | Descripción | Acceso |
|---|---|---|---|
| POST | /auth/register | Crea una cuenta de cliente y abre sesión | público |
| POST | /auth/login | Inicia sesión | público |
| POST | /auth/refresh | Entrega un token nuevo a partir del token vigente | sesión |
| GET | /auth/yo | Usuario de la sesión | sesión |
| GET | /productos | Lista de productos | público |
| GET | /productos/{id} | Detalle de un producto | público |
| POST | /productos | Crea un producto | admin |
| PUT | /productos/{id} | Actualiza un producto | admin |
| PATCH | /productos/{id}/activo | Oculta o muestra un producto | admin |
| DELETE | /productos/{id} | Elimina un producto (409 si ya tiene ventas) | admin |
| GET | /categorias | Lista de categorías | público |
| GET | /categorias/{id} | Detalle de una categoría | público |
| POST | /categorias | Crea una categoría | admin |
| PUT | /categorias/{id} | Actualiza una categoría | admin |
| DELETE | /categorias/{id} | Elimina una categoría sin productos | admin |
| GET | /boletas | Lista de todas las boletas | admin, vendedor |
| GET | /boletas/mias | Boletas del usuario con sesión | sesión |
| GET | /boletas/{id} | Detalle de una boleta (admin, vendedor o su dueño) | sesión |
| POST | /boletas | Crea una boleta y descuenta stock | cliente, admin |
| PATCH | /boletas/{id}/estado | Cambia el estado; al cancelar devuelve el stock | admin |
| GET | /usuarios | Lista de usuarios | admin |
| GET | /usuarios/{id} | Detalle de un usuario | admin |
| PATCH | /usuarios/{id}/rol | Cambia el rol (admin, vendedor, cliente) | admin |
| DELETE | /usuarios/{id} | Elimina un usuario (sus boletas se conservan) | admin |

Los errores responden `{ "mensaje": "..." }` con el código HTTP que corresponde (400, 401, 403, 404, 409).
En errores de validación se agrega `errores` con el detalle por campo.

`POST /boletas` recibe `{ direccion, detalles: [{ productoId, cantidad, talla }] }`. Los roles viajan como
`ADMIN`, `VENDEDOR` y `CLIENTE`. Los productos incluyen su `categoria` como objeto `{ id, nombre }`.

## Lógica de negocio (BoletaService)

- Máximo 4 pares por compra.
- Las líneas repetidas (mismo modelo y talla) se unen.
- Se rechaza un producto oculto o inexistente, una talla que el modelo no tiene y una compra que supere el stock.
- El total se calcula con los precios de la base de datos, no con lo que envía el cliente.
- Las filas de los productos se bloquean durante la compra para que dos clientes no se lleven el mismo par.
- Una boleta cancelada devuelve el stock y ya no se puede modificar.
- No se puede quitar el rol ni eliminar al último administrador, ni eliminar la propia cuenta (409).
- Un producto con ventas no se elimina (409): se oculta de la tienda en su lugar.

## Pruebas

```bash
mvn test
```

Pruebas con JUnit 5 y Mockito sobre `BoletaService`, `ProductoService`, `AuthService`, `UsuarioService` y
`JwtService`, más `ContratoJsonTest`, que comprueba que el JSON de entrada y salida coincide con el contrato
del frontend.

## Conexión con el frontend (React)

El frontend ya está hecho para este contrato (`docs/CONTRATO_API.md` en su repositorio). Solo hay que crear su
`.env` y levantar los dos proyectos:

```
VITE_API_URL=http://localhost:8080
```

Sin esa variable el frontend usa su backend simulado. El origen permitido por CORS se cambia con la variable
`FRONTEND_URL` (por defecto http://localhost:5173).
