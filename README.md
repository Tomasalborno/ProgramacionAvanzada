# Sistema de E-Commerce

**Examen Final Integrador – Programación Avanzada (2026)**

| | |
|---|---|
| Institución | Escuela Superior de Arte Multimedial Leonardo da Vinci |
| Carrera | Analista de Sistemas |
| Asignatura | Programación Avanzada |
| Docente | Emmanuel Bruno |
| Alumno | Tomás Albornoz |
| Repositorio | *(completar con la URL de GitHub)* |

Plataforma de comercio electrónico que se maneja desde un menú interactivo por consola y modela **todo el ciclo de vida de una compra**: catálogo, carrito, pago, orden, envío, seguimiento y post-venta (reclamos, devoluciones y calificaciones), con reportes de gestión. Toda la información se guarda en una base **SQLite** y sobrevive entre ejecuciones.

---

## 1. Requisitos y ejecución

| Requisito | Versión |
|---|---|
| Java (JDK) | 17 o superior |
| Maven | 3.8 o superior |
| Base de datos | SQLite, a través de `sqlite-jdbc` (Maven la descarga sola; no hay nada que instalar) |

```bash
# Compilar y ejecutar
mvn -q compile exec:java
```

- La base se crea sola en el archivo **`ecommerce.db`** (en la carpeta desde la que se ejecuta). Para empezar de cero basta con borrarlo.
- En **Windows**, si los acentos se ven mal, ejecutar antes `chcp 65001` en la consola.
- El menú usa la entrada estándar, por lo que debe ejecutarse desde una terminal.

### Primer uso

Si la base está vacía, el sistema crea un administrador inicial:

| Usuario | Contraseña |
|---|---|
| `admin@ecommerce.com` | `admin123` |

Para probar el sistema rápido, en la pantalla de inicio elegir **3. Cargar datos de demostración** (pide las credenciales del administrador). Se cargan 3 categorías, 6 productos (físicos, importados y digitales; uno sin stock a propósito) y un usuario por rol:

| Rol | Email | Contraseña |
|---|---|---|
| Cliente | `cliente@demo.com` | `cliente123` |
| Operador de Ventas | `operador@demo.com` | `operador123` |
| Responsable de Logística | `logistica@demo.com` | `logistica123` |

Los pagos son **simulados**. Datos de prueba: tarjeta `4111 1111 1111 1111` (cambiar un dígito la invalida) y CBU `0000003100010000000001`.

### Recorrido sugerido (5 minutos)

1. **Cliente** (`cliente@demo.com`): menú 3 → ver catálogo; menú 6 → agregar `TEC-001` x2 y `CUR-001`; menú 7 → *Finalizar compra* (envío estándar, tarjeta de crédito).
2. **Operador** (`operador@demo.com`): menú 7 → *Cambiar estado* de la orden: preparación → despachada → en tránsito → entregada.
3. **Cliente**: menú 10 → seguimiento e historial; menú 11 → generar un reclamo o solicitar una devolución; menú 3 → calificar el producto.
4. **Administrador**: menú 12 → *Reporte completo*.

Para ver una **transferencia** (pago pendiente): comprar con transferencia y, como operador, confirmar el pago en el menú 8.

---

## 2. Menú principal

```
=== SISTEMA E-COMMERCE ===
 1. Gestión de Usuarios          8. Procesamiento de Pagos
 2. Gestión de Roles             9. Gestión de Envíos
 3. Gestión de Productos        10. Seguimiento de Pedidos
 4. Gestión de Categorías       11. Reclamos y Devoluciones
 5. Gestión de Inventario       12. Reportes
 6. Carrito de Compras          13. Salir
 7. Órdenes de Compra
```

Las 13 opciones están visibles para todos; **cada acción valida el permiso del rol** (en las que piden datos, antes de pedirlos) y, si no corresponde, informa el error `PermisoDenegadoException` con un mensaje claro.

| Menú | Qué incluye |
|---|---|
| 1 Usuarios | registrar, modificar, eliminar, buscar (ID o email), listar, activar, desactivar |
| 2 Roles | ver roles y permisos, cambiar el rol de un usuario, listar por rol |
| 3 Productos | catálogo, búsquedas, alta de los 3 tipos, modificación, estado, descuentos, baja; **calificar** y ver valoraciones |
| 4 Categorías | alta, baja, modificación, consulta, asociar productos, activar/desactivar |
| 5 Inventario | ingreso, egreso, ajuste, consulta, productos sin stock, historial de movimientos |
| 6 Carrito | ver, agregar, eliminar, modificar cantidad, vaciar, subtotal y total |
| 7 Órdenes | **finalizar compra (checkout)**, mis órdenes, detalle, cambiar estado, cancelar, filtrar por estado |
| 8 Pagos | pagos pendientes, confirmar, rechazar, consultar el pago de una orden, medios disponibles |
| 9 Envíos | listar, buscar por código, actualizar estado, marcar demorado, corregir dirección |
| 10 Seguimiento | pedido, envío, historial de estados, fecha estimada |
| 11 Reclamos y Devoluciones | generar/consultar/resolver reclamos; solicitar/aprobar/rechazar/completar devoluciones |
| 12 Reportes | los 15 reportes obligatorios + reporte completo |

---

## 3. Roles y permisos

| Permiso | Cliente | Administrador | Operador de Ventas | Resp. de Logística |
|---|:-:|:-:|:-:|:-:|
| Consultar productos | ✔ | ✔ | | |
| Administrar carrito / comprar | ✔ | | | |
| Consultar pedidos | ✔ | | ✔ | ✔ |
| Generar reclamos | ✔ | | | |
| Solicitar devoluciones / calificar | ✔ | | | |
| Gestionar usuarios, productos, categorías, inventario | | ✔ | | |
| Consultar reportes | | ✔ | | |
| Administrar órdenes, confirmar pagos, gestionar estados | | | ✔ | |
| Resolver reclamos y gestionar devoluciones | | | ✔ | |
| Gestionar envíos y actualizar entregas | | | | ✔ |

> El enunciado no asigna quién resuelve reclamos y devoluciones. Se definió que lo hace el **Operador de Ventas** (ver *Supuestos*).

---

## 4. Arquitectura

```
 ui (consola)  ──►  facade / service  ──►  dao (interfaces)  ──►  SQLite
 menús, entrada     reglas de negocio       DAOFactory              ecommerce.db
 validada           permisos, transacciones
        └────────────  model (entidades, enums, interfaces)  ────────────┘
```

Cada capa solo conoce a la siguiente y **los servicios dependen de interfaces DAO, no de SQLite**. Por eso toda la lógica se prueba con DAOs en memoria.

```
src/main/java/com/ecommerce
├── Main.java            punto de entrada
├── ui/                  consola, menús (Template Method), sesión, datos de demostración
├── facade/              CheckoutFacade
├── service/             Usuario, Categoria, Producto, Inventario, Carrito, Orden,
│                        Envio, Seguimiento, Reclamo, Devolucion, Calificacion, Reporte
├── builder/             OrdenBuilder
├── strategy/            procesadores de pago + ProcesadorPagoFactory
├── dao/                 interfaces DAO, DAOFactory, TransaccionManager
│   └── sqlite/          implementaciones SQLite
├── model/               entidades, enums y máquinas de estado
├── interfaces/          ProcesadorPago, Mostrable, Calculable, Descontable, Enviable
├── exception/           excepciones personalizadas
├── util/                Validador, Autorizacion, PasswordUtil, ConexionDB, Redondeo
└── demo/                PruebaPersistencia
src/main/resources/schema.sql    esquema de la base (se aplica al iniciar)
src/test/java/                   pruebas (ver sección 9)
```

---

## 5. Patrones de diseño

| Patrón | Clase(s) | Para qué se usa |
|---|---|---|
| **DAO** *(obligatorio)* | `UsuarioDAO`, `ProductoDAO`, `OrdenDAO`… y sus `Sqlite…DAO` | Toda la persistencia pasa por DAOs; ningún servicio escribe SQL |
| **Abstract Factory** *(obligatorio)* | `DAOFactory` / `SqliteDAOFactory` | Crea la familia completa de DAOs; cambiar de tecnología = otra fábrica |
| **Strategy** *(obligatorio)* | `ProcesadorPago` + 5 estrategias de pago | Cada medio implementa su propio `procesarPago`; cero `if (tipoPago…)` |
| Factory (registro) | `ProcesadorPagoFactory` | Elige la estrategia con un `EnumMap`, sin cadenas de `if` |
| Builder *(extra)* | `OrdenBuilder` | Arma y valida la orden paso a paso (cliente, ítems, envío) |
| Facade *(extra)* | `CheckoutFacade` | Una sola llamada coordina carrito, cobro, orden, stock y envío |
| Singleton *(extra)* | `ConexionDB` | Una única conexión SQLite para toda la aplicación |
| Template Method | `MenuBase` | Esqueleto común de todos los submenús |
| Máquina de estados | `EstadoOrden`, `EstadoReclamo`, `EstadoDevolucion` | Transiciones válidas definidas en el propio enum |

No se implementaron **Observer** ni **Decorator** (ver la fundamentación para el motivo y cómo se integrarían).

---

## 6. Modelo y reglas principales

### Productos

`Producto` es **abstracta** y tiene tres subclases que calculan el precio final de forma distinta (polimorfismo):

| Tipo | Precio final | Particularidades |
|---|---|---|
| `ProductoFisico` | base × (1 − descuento) × 1,21 (IVA) | dimensiones, requiere envío, controla stock |
| `ProductoImportado` | base × (1 − descuento) × (1 + arancel) × 1,21 | país de origen y arancel |
| `ProductoDigital` | base × (1 − descuento) × 1,21 | URL de descarga; **sin stock ni envío**, entrega inmediata |

Estados: `ACTIVO`, `INACTIVO`, `SIN_STOCK` (lo asigna el inventario solo) y `SUSPENDIDO`. Un cliente solo ve productos `ACTIVO`.

### Medios de pago (Strategy)

| Medio | Regla de aceptación | Resultado |
|---|---|---|
| Tarjeta de crédito | 16 dígitos válidos (algoritmo de Luhn), tope $1.000.000 | Aprobado al instante |
| Tarjeta de débito | 16 dígitos válidos (Luhn), tope $300.000 | Aprobado al instante |
| Transferencia | CBU de 22 dígitos | **Pendiente** hasta que un operador confirma; el stock queda reservado |
| Billetera virtual | cuenta informada, tope $150.000 | Aprobado al instante |
| Contra entrega | tope $300.000, no admite envío internacional ni compras 100% digitales | Pedido liberado; **se cobra al entregar** |

### Envíos

| Tipo | Costo | Demora estimada |
|---|---|---|
| Retiro en sucursal | $0 | 2 días |
| Estándar | $1.500 + $300 por kg | 5 días |
| Express | $3.000 + $600 por kg | 2 días |
| Internacional | $15.000 + $2.500 por kg | 15 días |

El costo se calcula con el peso de los productos físicos del carrito. Una compra solo con productos digitales no genera envío.

### Estados de una orden

```
CREADA → PENDIENTE_PAGO → PAGADA → PREPARACION → DESPACHADA → EN_TRANSITO → ENTREGADA → DEVUELTA
   │            │            │           │
   └────────────┴────────────┴───────────┴──► CANCELADA   (devuelve stock y reembolsa el pago)

PAGADA → ENTREGADA  solo para entregas digitales (sin envío)
```

Un salto de estado inválido lanza `DatosInvalidosException`. El estado del envío y el del pago se sincronizan automáticamente con el de la orden.

### Flujo del checkout (`CheckoutFacade`)

1. Verificar permiso y que el carrito no esté vacío ni haya perdido stock.
2. Elegir la estrategia de pago (factory).
3. Construir y validar la orden (Builder) **antes de cobrar**.
4. Cobrar. Si el pago es rechazado, **no se crea la orden, no se descuenta stock y el carrito queda intacto**.
5. En **una transacción**: guardar la orden, descontar stock (con su movimiento) y vaciar el carrito.

### Post-venta

- **Reclamos**: `ABIERTO → EN_REVISION → RESUELTO / RECHAZADO`. Resolver o rechazar exige una respuesta al cliente. No se admiten dos reclamos en curso para la misma orden.
- **Devoluciones**: solo productos físicos de órdenes entregadas, dentro de **30 días**, por unidades que no estén ya devueltas o en trámite. Al completarse el producto vuelve al stock; si se devolvió todo lo devolvible, la orden pasa a `DEVUELTA` y se reembolsa el pago.
- **Calificaciones**: puntaje de 1 a 5 con comentario opcional, solo de productos efectivamente recibidos y una vez por cliente y producto.

---

## 7. Persistencia

- **SQLite**, archivo `ecommerce.db`, esquema en `src/main/resources/schema.sql` (se crea al iniciar si no existe).
- **14 tablas**: `usuarios`, `categorias`, `productos`, `movimientos_stock`, `carritos`, `items_carrito`, `ordenes`, `items_orden`, `pagos`, `envios`, `historial_estados`, `reclamos`, `devoluciones`, `calificaciones`.
- Se persisten las 6 entidades obligatorias (usuarios, productos, categorías, inventario, órdenes y reclamos) y además carrito, devoluciones y calificaciones.
- La jerarquía de productos se guarda en **una sola tabla** con la columna `tipo` como discriminador.
- La orden se guarda como un **agregado** (ítems, pago, envío e historial juntos) y conserva una “foto” de producto y precio al momento de la compra.
- La base refuerza las reglas con `UNIQUE`, `CHECK` (precio > 0, stock ≥ 0, puntaje 1–5…) y claves foráneas, como segunda barrera detrás de las validaciones de Java.
- Las operaciones compuestas (stock + movimiento, checkout, cancelaciones) usan `TransaccionManager`: o se aplican todas o ninguna.

---

## 8. Validaciones y excepciones

| Validación del enunciado | Dónde se aplica | Excepción |
|---|---|---|
| Emails duplicados | `UsuarioService` + `UNIQUE` en la base | `DatosInvalidosException` |
| Productos duplicados | `ProductoService` + `UNIQUE` | `ProductoDuplicadoException` |
| Categorías duplicadas | `CategoriaService` + `UNIQUE` | `DatosInvalidosException` |
| Stock negativo / ventas sobre el stock / compras sin stock | `Producto`, `InventarioService`, `CarritoService` | `StockInsuficienteException` |
| Cantidades inválidas, campos vacíos, precios ≤ 0, datos inválidos | `Validador` y constructores del modelo | `DatosInvalidosException` |
| Pagos inválidos | estrategias de pago | `PagoRechazadoException` |
| Carrito vacío | `CarritoService.validarParaCheckout` | `CarritoVacioException` |
| Órdenes / envíos / usuarios / categorías / productos inexistentes | servicios | `OrdenNoEncontradaException`, `EnvioNoEncontradoException`, `UsuarioNoEncontradoException`, `CategoriaNoEncontradaException`, `ProductoNoEncontradoException` |
| Acciones sin permisos | `Autorizacion` | `PermisoDenegadoException` |
| Opciones incorrectas en el menú | `Consola.leerOpcion` | mensaje y se vuelve a preguntar |

Las **11 excepciones obligatorias** están implementadas, más `ReclamoNoEncontradoException` y `DevolucionNoEncontradaException`. Todas heredan de `EcommerceException`. `PersistenciaException` (errores técnicos de base de datos) es no verificada.

Otras reglas: no se puede eliminar, desactivar ni quitar el rol al **último administrador activo**; nadie puede desactivarse o eliminarse a sí mismo; un usuario con órdenes se desactiva, no se elimina; un cliente nunca ve las órdenes, envíos, reclamos o devoluciones de otro.

---

## 9. Reportes

Todos requieren el permiso de reportes (Administrador):

| # | Reporte | Criterio |
|---|---|---|
| 1 | Cantidad total de usuarios | |
| 2 | Cantidad de clientes | rol Cliente |
| 3 | Cantidad de productos | |
| 4 | Productos por categoría | incluye categorías vacías |
| 5 | Productos sin stock | solo los que controlan stock (no los digitales) |
| 6 | Productos más vendidos | unidades netas de devoluciones completadas |
| 7 | Órdenes generadas | |
| 8 | Órdenes por estado | todos los estados, también los que están en cero |
| 9 | Recaudación total | solo pagos aprobados, menos devoluciones parciales completadas |
| 10 | Recaudación por método de pago | el contra entrega se cuenta al entregarse |
| 11 | Clientes con más compras | cuenta órdenes pagadas, no canceladas ni devueltas |
| 12 | Reclamos abiertos | abiertos + en revisión |
| 13 | Reclamos resueltos | |
| 14 | Envíos pendientes | envíos aún sin preparar (se informa también cuántos están en curso) |
| 15 | Envíos entregados | |

Una **venta** es una orden pagada (o con contra entrega comprometido) que no fue cancelada ni devuelta.

---

## 10. Pruebas

El proyecto incluye ejecutores de prueba propios (sin dependencias externas). Los servicios se prueban con **DAOs en memoria**, sin necesidad de base de datos:

```bash
mvn -q compile exec:java -Dexec.classpathScope=test -Dexec.mainClass=com.ecommerce.<Clase>
```

| Clase | Qué verifica | Verificaciones |
|---|---|:-:|
| `PruebaServicios` | usuarios, roles, categorías y productos, permisos y duplicados | 45 |
| `PruebaInventarioCarrito` | stock, historial, carrito y precios vigentes | 44 |
| `PruebaCheckout` | checkout, los 5 medios de pago, estados, cancelaciones, privacidad | 67 |
| `PruebaPostCompra` | envíos, seguimiento, reclamos, devoluciones y calificaciones | 90 |
| `PruebaReportes` | los 15 reportes con datos conocidos y permisos | 21 |
| `PruebaMenu` | sesión completa del menú con teclado simulado (login, compra, entrega, reportes) | 22 |
| **Total** | | **289** |

La persistencia real con **SQLite** se prueba con:

```bash
mvn -q compile exec:java -Dexec.mainClass=com.ecommerce.demo.PruebaPersistencia
```

Guarda datos de todas las entidades, cierra la base, la vuelve a abrir y comprueba que todo se recuperó. También verifica el *rollback* de una transacción fallida.

---

## 11. Cumplimiento del enunciado

| Requisito | Estado |
|---|---|
| Menú interactivo por consola con las 13 opciones | ✔ `ui/MenuPrincipal` |
| Persistencia entre ejecuciones (SQLite) | ✔ 14 tablas |
| Patrón DAO y fábrica de DAOs | ✔ `dao/`, `DAOFactory` |
| Strategy para pagos con la interfaz `ProcesadorPago` | ✔ 5 estrategias |
| Clase abstracta `Producto` + `ProductoFisico`, `ProductoDigital`, `ProductoImportado` | ✔ |
| Módulos: usuarios, roles, productos, categorías, inventario, carrito, órdenes, pagos, envíos, seguimiento, post-compra | ✔ |
| Al menos 3 interfaces | ✔ 5 (`ProcesadorPago`, `Mostrable`, `Calculable`, `Descontable`, `Enviable`) |
| Colecciones genéricas | ✔ `ArrayList`, `HashMap`, `LinkedHashMap`, `EnumMap`, `EnumSet` |
| Validaciones obligatorias y excepciones personalizadas | ✔ ver sección 8 |
| 15 reportes obligatorios | ✔ ver sección 9 |
| Patrones extra | ✔ Builder, Facade, Singleton (no: Observer, Decorator) |
| Documentación UML (clases y casos de uso, PDF) | ver `docs/` |
| Fundamentación de diseño | ✔ `docs/Fundamentacion_de_Diseno.txt` |
| Git y commits progresivos | ver el repositorio |

---

## 12. Supuestos y limitaciones

**Supuestos** (el enunciado no los define):

- Reclamos y devoluciones los gestiona el **Operador de Ventas**; el cliente los inicia. Se agregaron los permisos `SOLICITAR_DEVOLUCIONES`, `CALIFICAR_PRODUCTOS`, `GESTIONAR_RECLAMOS` y `GESTIONAR_DEVOLUCIONES`.
- Los productos digitales no llevan stock, peso ni envío.
- Plazo de devolución de 30 días; topes de pago, tarifas de envío e IVA (21 %) son valores de ejemplo.
- El stock se **reserva al generar la orden**, aun cuando el pago quede pendiente.

**Limitaciones conocidas:**

- Los pagos son una simulación; no hay conexión con pasarelas reales.
- Las contraseñas se guardan con SHA-256 sin sal (mejora: PBKDF2 o bcrypt) y se ven al tipearlas en consola.
- Pensado para un usuario a la vez: una única conexión y sin control de concurrencia.
- El cobro se simula antes de la transacción de guardado; en un sistema real habría que anular el cobro si esa transacción fallara.

---

## 13. Documentación y entrega

```
docs/
├── UML_Diagrama_de_Clases.pdf
├── UML_Casos_de_Uso.pdf
└── Fundamentacion_de_Diseno.txt
```

Estructura del `.zip` de entrega: código fuente completo, proyecto ejecutable (`pom.xml`), documentación UML en PDF, este `README.md`, la fundamentación de diseño, el repositorio Git (`.git`) y la evidencia de commits.
