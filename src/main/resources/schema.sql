-- Esquema de la base de datos del E-Commerce (SQLite)

CREATE TABLE IF NOT EXISTS usuarios (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre        TEXT NOT NULL,
    apellido      TEXT NOT NULL,
    email         TEXT NOT NULL UNIQUE COLLATE NOCASE,
    password_hash TEXT NOT NULL,
    fecha_alta    TEXT NOT NULL,
    estado        TEXT NOT NULL,
    rol           TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS categorias (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    nombre      TEXT NOT NULL UNIQUE COLLATE NOCASE,
    descripcion TEXT NOT NULL,
    estado      TEXT NOT NULL
);

-- Herencia de Producto mapeada en una sola tabla (columna "tipo" como discriminador)
CREATE TABLE IF NOT EXISTS productos (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    codigo       TEXT NOT NULL UNIQUE COLLATE NOCASE,
    nombre       TEXT NOT NULL,
    descripcion  TEXT NOT NULL,
    precio       REAL NOT NULL CHECK (precio > 0),
    categoria_id INTEGER NOT NULL REFERENCES categorias(id),
    stock        INTEGER NOT NULL CHECK (stock >= 0),
    peso         REAL NOT NULL CHECK (peso >= 0),
    estado       TEXT NOT NULL,
    descuento    REAL NOT NULL DEFAULT 0,
    tipo         TEXT NOT NULL,
    dimensiones  TEXT,
    url_descarga TEXT,
    tamanio_mb   REAL,
    pais_origen  TEXT,
    arancel      REAL
);

-- Historial inmutable de movimientos de inventario
CREATE TABLE IF NOT EXISTS movimientos_stock (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    producto_id     INTEGER NOT NULL REFERENCES productos(id),
    tipo            TEXT NOT NULL,
    cantidad        INTEGER NOT NULL,
    stock_anterior  INTEGER NOT NULL,
    stock_resultante INTEGER NOT NULL CHECK (stock_resultante >= 0),
    fecha           TEXT NOT NULL,
    motivo          TEXT NOT NULL
);

-- Carrito de compras: un carrito por cliente
CREATE TABLE IF NOT EXISTS carritos (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    usuario_id INTEGER NOT NULL UNIQUE REFERENCES usuarios(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS items_carrito (
    carrito_id      INTEGER NOT NULL REFERENCES carritos(id) ON DELETE CASCADE,
    producto_id     INTEGER NOT NULL REFERENCES productos(id) ON DELETE CASCADE,
    cantidad        INTEGER NOT NULL CHECK (cantidad > 0),
    precio_unitario REAL NOT NULL CHECK (precio_unitario >= 0),
    PRIMARY KEY (carrito_id, producto_id)
);

-- Órdenes de compra. Una orden agrupa ítems, pago, envío e historial de estados.
CREATE TABLE IF NOT EXISTS ordenes (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    cliente_id  INTEGER NOT NULL REFERENCES usuarios(id),
    fecha       TEXT NOT NULL,
    subtotal    REAL NOT NULL CHECK (subtotal > 0),
    costo_envio REAL NOT NULL CHECK (costo_envio >= 0),
    total       REAL NOT NULL CHECK (total > 0),
    estado      TEXT NOT NULL
);

-- Foto del producto al comprar: sin clave foránea a productos para conservar el historial
CREATE TABLE IF NOT EXISTS items_orden (
    orden_id        INTEGER NOT NULL REFERENCES ordenes(id) ON DELETE CASCADE,
    producto_id     INTEGER NOT NULL,
    codigo          TEXT NOT NULL,
    nombre          TEXT NOT NULL,
    cantidad        INTEGER NOT NULL CHECK (cantidad > 0),
    precio_unitario REAL NOT NULL CHECK (precio_unitario >= 0)
);

CREATE TABLE IF NOT EXISTS pagos (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    orden_id   INTEGER NOT NULL UNIQUE REFERENCES ordenes(id) ON DELETE CASCADE,
    medio      TEXT NOT NULL,
    monto      REAL NOT NULL CHECK (monto > 0),
    estado     TEXT NOT NULL,
    fecha      TEXT NOT NULL,
    referencia TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS envios (
    id                 INTEGER PRIMARY KEY AUTOINCREMENT,
    orden_id           INTEGER NOT NULL UNIQUE REFERENCES ordenes(id) ON DELETE CASCADE,
    codigo_seguimiento TEXT NOT NULL UNIQUE,
    direccion          TEXT NOT NULL,
    provincia          TEXT NOT NULL,
    ciudad             TEXT NOT NULL,
    codigo_postal      TEXT NOT NULL,
    tipo               TEXT NOT NULL,
    estado             TEXT NOT NULL,
    costo              REAL NOT NULL CHECK (costo >= 0),
    fecha_estimada     TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS historial_estados (
    id       INTEGER PRIMARY KEY AUTOINCREMENT,
    orden_id INTEGER NOT NULL REFERENCES ordenes(id) ON DELETE CASCADE,
    estado   TEXT NOT NULL,
    fecha    TEXT NOT NULL,
    detalle  TEXT NOT NULL
);

-- Post compra
CREATE TABLE IF NOT EXISTS reclamos (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    cliente_id INTEGER NOT NULL REFERENCES usuarios(id),
    orden_id   INTEGER NOT NULL REFERENCES ordenes(id) ON DELETE CASCADE,
    motivo     TEXT NOT NULL,
    fecha      TEXT NOT NULL,
    estado     TEXT NOT NULL,
    respuesta  TEXT
);

CREATE TABLE IF NOT EXISTS devoluciones (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    cliente_id  INTEGER NOT NULL REFERENCES usuarios(id),
    orden_id    INTEGER NOT NULL REFERENCES ordenes(id) ON DELETE CASCADE,
    producto_id INTEGER NOT NULL,
    codigo      TEXT NOT NULL,
    nombre      TEXT NOT NULL,
    cantidad    INTEGER NOT NULL CHECK (cantidad > 0),
    motivo      TEXT NOT NULL,
    fecha       TEXT NOT NULL,
    estado      TEXT NOT NULL,
    monto       REAL NOT NULL CHECK (monto >= 0),
    respuesta   TEXT
);

CREATE TABLE IF NOT EXISTS calificaciones (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    cliente_id  INTEGER NOT NULL REFERENCES usuarios(id) ON DELETE CASCADE,
    producto_id INTEGER NOT NULL REFERENCES productos(id) ON DELETE CASCADE,
    puntaje     INTEGER NOT NULL CHECK (puntaje BETWEEN 1 AND 5),
    comentario  TEXT NOT NULL DEFAULT '',
    fecha       TEXT NOT NULL,
    UNIQUE (cliente_id, producto_id)
);
