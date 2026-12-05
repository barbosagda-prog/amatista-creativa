/*
 * Catálogo de Amatista Creativa.
 *
 * Los datos llegan con GET /api/products (fetch) y la interfaz se dibuja en el
 * navegador. Sin framework, el patrón equivale al de componentes + estado:
 *
 *   estado        -> objeto único con todo lo que cambia (≈ useState / store)
 *   setEstado()   -> único punto que modifica el estado y vuelve a pintar
 *   Componentes   -> funciones que reciben datos y devuelven un nodo del DOM
 *   pintar*()     -> montan los componentes dentro de su contenedor
 */

// ---------- Constantes y utilidades ----------
const API_PRODUCTOS = "/api/products";
const CLAVE = "amatista-carrito";

const COLOR_HEX = {
    "Rojo": "#FF3B3B", "Azul": "#0A2FD0", "Amarillo": "#FFE156",
    "Verde oliva": "#5C7410", "Negro": "#000000", "Naranja": "#FF9800",
    "Azul oscuro": "#0B2A5B", "Verde oscuro": "#163A0F", "Verde": "#00803E",
    "Rosado": "#FFC0C7", "Celeste": "#8FD8FF", "Verde claro": "#BFEFB0",
    "Amarillo lima": "#E6FF6B", "Lila": "#DDB6F7", "Verde militar": "#6B7565",
    "Blanco": "#FFFFFF",
};

const pesos = new Intl.NumberFormat("es-CO", {
    style: "currency",
    currency: "COP",
    maximumFractionDigits: 0,
});

// Crea un elemento: h("div", { className: "x", onclick: fn }, hijo1, hijo2)
// Usa textContent, nunca innerHTML, así los datos de la API no inyectan HTML.
function h(etiqueta, props = {}, ...hijos) {
    const el = document.createElement(etiqueta);
    for (const [clave, valor] of Object.entries(props)) {
        if (valor === null || valor === undefined || valor === false) continue;
        if (clave === "className") el.className = valor;
        else if (clave === "dataset") Object.assign(el.dataset, valor);
        else if (clave === "hidden") el.hidden = Boolean(valor);
        else if (clave.startsWith("on") && typeof valor === "function") {
            el.addEventListener(clave.slice(2), valor);
        } else el.setAttribute(clave, valor === true ? "" : String(valor));
    }
    const agregarHijos = (lista) => lista.forEach((hijo) => {
        if (Array.isArray(hijo)) agregarHijos(hijo);
        else if (hijo !== null && hijo !== undefined && hijo !== false) {
            el.append(hijo instanceof Node ? hijo : document.createTextNode(String(hijo)));
        }
    });
    agregarHijos(hijos);
    return el;
}

function on(selector, evento, fn) {
    const el = document.querySelector(selector);
    if (!el) {
        console.warn("Falta el elemento", selector);
        return;
    }
    el.addEventListener(evento, fn);
}

// ---------- Estado ----------
function cargarCarrito() {
    try {
        return JSON.parse(localStorage.getItem(CLAVE)) || [];
    } catch {
        return [];
    }
}

function guardarCarrito(carrito) {
    try {
        localStorage.setItem(CLAVE, JSON.stringify(carrito));
    } catch {
        // si el navegador bloquea el almacenamiento, el carrito sigue en memoria
    }
}

const estado = {
    productos: [],            // respuesta ya procesada de GET /api/products
    carga: "cargando",        // "cargando" | "listo" | "error"
    categoria: "all",         // filtro activo
    seleccion: {},            // { [idProducto]: { color, talla, aviso } }
    carrito: cargarCarrito(), // persistido en localStorage
    panelAbierto: false,
};

// Qué partes de la pantalla dependen de cada dato del estado.
const dependencias = {
    productos: [pintarEstadoCatalogo, pintarFiltros, pintarCatalogo],
    carga: [pintarEstadoCatalogo],
    categoria: [pintarFiltros, pintarCatalogo],
    carrito: [pintarCarrito],
    panelAbierto: [pintarPanel],
};

function setEstado(parche) {
    const pendientes = new Set();
    for (const [clave, valor] of Object.entries(parche)) {
        estado[clave] = valor;
        (dependencias[clave] || []).forEach((fn) => pendientes.add(fn));
    }
    if (parche.carrito) guardarCarrito(estado.carrito);
    pendientes.forEach((fn) => fn());
}

// La selección de color/talla es del producto: solo se redibuja esa tarjeta.
function setSeleccion(id, parche) {
    estado.seleccion[id] = { ...estado.seleccion[id], ...parche };
    const producto = estado.productos.find((p) => p.id === id);
    const actual = document.querySelector('.card[data-id="' + CSS.escape(id) + '"]');
    if (producto && actual) actual.replaceWith(TarjetaProducto(producto));
}

// ---------- Datos: GET /api/products ----------
function procesarProductos(datos) {
    if (!Array.isArray(datos)) throw new Error("La API no devolvió una lista");
    return datos
        .filter((p) => p && p.id && p.name)
        .map((p) => ({
            id: String(p.id),
            category: p.category || "Otros",
            name: p.name,
            description: p.description || "",
            priceUnit: Number(p.priceUnit) || 0,
            priceWholesale: p.priceWholesale == null ? null : Number(p.priceWholesale),
            colors: Array.isArray(p.colors) ? p.colors : [],
            shapes: Array.isArray(p.shapes) ? p.shapes : [],
            sizes: Array.isArray(p.sizes) ? p.sizes : [],
            imageUrl: p.imageUrl || null,
        }));
}

// Agrupa por categoría respetando el orden en que llegan.
function agruparPorCategoria(productos) {
    const grupos = new Map();
    productos.forEach((p) => {
        if (!grupos.has(p.category)) grupos.set(p.category, []);
        grupos.get(p.category).push(p);
    });
    return grupos;
}

async function cargarProductos() {
    setEstado({ carga: "cargando" });
    try {
        const resp = await fetch(API_PRODUCTOS, { headers: { Accept: "application/json" } });
        if (!resp.ok) throw new Error("estado " + resp.status);
        const productos = procesarProductos(await resp.json());
        const hayCategoria = productos.some((p) => p.category === estado.categoria);
        setEstado({
            productos,
            carga: "listo",
            categoria: hayCategoria ? estado.categoria : "all",
        });
    } catch (err) {
        console.error("No se pudo cargar GET " + API_PRODUCTOS, err);
        setEstado({ carga: "error" });
    }
}

// ---------- Componentes ----------
function Chip(texto, categoria, activo) {
    return h("button", {
        type: "button",
        className: "chip" + (activo ? " active" : ""),
        dataset: { cat: categoria },
    }, texto);
}

function Opciones(p) {
    const sel = estado.seleccion[p.id] || {};
    const bloques = [];

    if (p.colors.length > 0) {
        bloques.push(h("div", { className: "swatches" },
            h("span", { className: "opt-label" }, "Color: ",
                h("strong", { className: "color-name" }, sel.color || "elige uno")),
            h("div", { className: "swatch-list" }, p.colors.map((c) => h("button", {
                type: "button",
                className: "swatch",
                title: c,
                "aria-label": c,
                "aria-pressed": String(sel.color === c),
                dataset: { color: c },
                style: "background:" + (COLOR_HEX[c] || "#cccccc"),
            })))));
    }
    if (p.shapes.length > 0) {
        bloques.push(h("div", { className: "shapes" },
            p.shapes.map((s) => h("span", { className: "shape" }, s))));
    }
    if (p.sizes.length > 0) {
        bloques.push(h("div", { className: "sizes" },
            h("span", { className: "sizes-label" }, "Talla:"),
            p.sizes.map((s) => h("button", {
                type: "button",
                className: "size-btn",
                "aria-pressed": String(sel.talla === s),
            }, s))));
    }
    return bloques;
}

function TarjetaProducto(p) {
    const sel = estado.seleccion[p.id] || {};
    return h("article", {
        className: "card product",
        dataset: { id: p.id, nombre: p.name, precio: p.priceUnit },
    },
        h("div", { className: "card-media" },
            h("span", { className: "ph", "aria-hidden": "true" }, "✦"),
            p.imageUrl && h("img", {
                src: p.imageUrl,
                alt: p.name,
                loading: "lazy",
                onerror: (e) => e.target.remove(),
            })),
        h("div", { className: "card-body" },
            h("h3", {}, p.name),
            p.description && h("p", { className: "desc" }, p.description),
            h("div", { className: "prices" },
                h("span", { className: "price" }, pesos.format(p.priceUnit)),
                h("span", { className: "price-note" }, p.priceWholesale != null ? "unidad" : "")),
            p.priceWholesale != null &&
                h("p", { className: "price-w" }, "Por mayor: " + pesos.format(p.priceWholesale)),
            Opciones(p),
            h("p", { className: "opt-msg", hidden: !sel.aviso }, sel.aviso || ""),
            h("div", { className: "card-actions" },
                h("button", { type: "button", className: "btn-buy add-btn" }, "Agregar al carrito"),
                h("a", {
                    className: "btn-wa order-btn",
                    target: "_blank",
                    rel: "noopener",
                    href: "https://wa.me/" + document.body.dataset.wa,
                }, "Pedir por WhatsApp"))));
}

function SeccionCategoria(categoria, productos) {
    return h("section", { className: "category-section", dataset: { cat: categoria } },
        h("h2", { className: "section-title" }, categoria),
        h("div", { className: "grid" }, productos.map(TarjetaProducto)));
}

function ItemCarrito(p) {
    const detalle = [p.color, p.talla && "Talla " + p.talla].filter(Boolean).join(" · ");
    return h("li", { className: "cart-item" },
        h("div", {},
            h("strong", {}, p.nombre),
            h("small", {}, detalle),
            h("span", {}, pesos.format(p.precio * p.cantidad))),
        h("div", { className: "qty" },
            BotonCantidad("−", p.key, -1),
            h("span", {}, p.cantidad),
            BotonCantidad("+", p.key, 1)));
}

function BotonCantidad(texto, key, delta) {
    return h("button", {
        type: "button",
        className: "qty-btn",
        dataset: { key, delta },
        "aria-label": delta > 0 ? "Aumentar cantidad" : "Disminuir cantidad",
    }, texto);
}

// ---------- Pintar (monta los componentes en la página) ----------
function pintarEstadoCatalogo() {
    const aviso = document.querySelector("#estado-catalogo");
    if (!aviso) return;
    aviso.replaceChildren();
    aviso.hidden = false;

    if (estado.carga === "cargando") {
        aviso.textContent = "Cargando productos…";
    } else if (estado.carga === "error") {
        aviso.append("No pudimos cargar los productos. ",
            h("button", { type: "button", className: "btn-ghost reintentar" }, "Reintentar"));
    } else if (estado.productos.length === 0) {
        aviso.textContent = "Todavía no hay productos disponibles.";
    } else {
        aviso.hidden = true;
    }
}

function pintarFiltros() {
    const nav = document.querySelector("#filtros");
    if (!nav) return;
    const grupos = agruparPorCategoria(estado.productos);
    nav.replaceChildren(
        Chip("Todos", "all", estado.categoria === "all"),
        ...[...grupos].map(([cat, lista]) =>
            Chip(cat + " (" + lista.length + ")", cat, estado.categoria === cat)));
}

function pintarCatalogo() {
    const cont = document.querySelector("#productos");
    if (!cont) return;
    const grupos = agruparPorCategoria(estado.productos);
    cont.replaceChildren(
        ...[...grupos]
            .filter(([cat]) => estado.categoria === "all" || estado.categoria === cat)
            .map(([cat, lista]) => SeccionCategoria(cat, lista)));
}

function totalCarrito() {
    return estado.carrito.reduce((suma, p) => suma + p.precio * p.cantidad, 0);
}

function pintarCarrito() {
    const unidades = estado.carrito.reduce((n, p) => n + p.cantidad, 0);

    const contador = document.querySelector(".cart-btn b");
    if (contador) contador.textContent = String(unidades).padStart(2, "0");

    const vacio = document.querySelector("#carrito-vacio");
    if (vacio) vacio.hidden = estado.carrito.length > 0;

    const total = document.querySelector("#total");
    if (total) total.textContent = pesos.format(totalCarrito());

    const ul = document.querySelector("#lista-carrito");
    if (ul) ul.replaceChildren(...estado.carrito.map(ItemCarrito));
}

function pintarPanel() {
    const panel = document.querySelector("#mini-carrito");
    const fondo = document.querySelector("#overlay");
    if (panel) panel.hidden = !estado.panelAbierto;
    if (fondo) fondo.hidden = !estado.panelAbierto;
}

// ---------- Acciones sobre el carrito ----------
function agregar(item) {
    const key = [item.id, item.color, item.talla].join("|");
    const existe = estado.carrito.some((p) => p.key === key);
    setEstado({
        carrito: existe
            ? estado.carrito.map((p) => (p.key === key ? { ...p, cantidad: p.cantidad + 1 } : p))
            : [...estado.carrito, { ...item, key, cantidad: 1 }],
    });
}

function cambiarCantidad(key, delta) {
    setEstado({
        carrito: estado.carrito
            .map((p) => (p.key === key ? { ...p, cantidad: p.cantidad + delta } : p))
            .filter((p) => p.cantidad > 0),
    });
}

// ---------- Eventos ----------
on("#abrir-carrito", "click", () => setEstado({ panelAbierto: true }));
on("#cerrar-carrito", "click", () => setEstado({ panelAbierto: false }));
on("#overlay", "click", () => setEstado({ panelAbierto: false }));
document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") setEstado({ panelAbierto: false });
});

on("#lista-carrito", "click", (e) => {
    const boton = e.target.closest(".qty-btn");
    if (!boton) return;
    cambiarCantidad(boton.dataset.key, Number(boton.dataset.delta));
});

on("#vaciar", "click", () => setEstado({ carrito: [] }));

on("#ir-pagar", "click", (e) => {
    if (estado.carrito.length === 0) e.preventDefault();
});

on("#filtros", "click", (e) => {
    const chip = e.target.closest(".chip");
    if (!chip) return;
    setEstado({ categoria: chip.dataset.cat });
    document.querySelector("#catalogo").scrollIntoView({ behavior: "smooth" });
});

on("#estado-catalogo", "click", (e) => {
    if (e.target.closest(".reintentar")) cargarProductos();
});

// Devuelve { color, talla } o null si falta elegir algo (y avisa en la tarjeta).
function leerOpciones(p) {
    const sel = estado.seleccion[p.id] || {};
    const faltan = [];
    if (p.colors.length > 0 && !sel.color) faltan.push("el color");
    if (p.sizes.length > 0 && !sel.talla) faltan.push("la talla");

    if (faltan.length > 0) {
        setSeleccion(p.id, { aviso: "Elige " + faltan.join(" y ") + " antes de continuar." });
        return null;
    }
    return { color: sel.color || "", talla: sel.talla || "" };
}

on("#catalogo", "click", (e) => {
    const card = e.target.closest(".card");
    if (!card) return;
    const producto = estado.productos.find((p) => p.id === card.dataset.id);
    if (!producto) return;

    const color = e.target.closest(".swatch");
    if (color) {
        setSeleccion(producto.id, { color: color.dataset.color, aviso: null });
        return;
    }

    const talla = e.target.closest(".size-btn");
    if (talla) {
        setSeleccion(producto.id, { talla: talla.textContent.trim(), aviso: null });
        return;
    }

    const agregarBtn = e.target.closest(".add-btn");
    if (agregarBtn) {
        const opciones = leerOpciones(producto);
        if (!opciones) return;
        agregar({
            id: producto.id,
            nombre: producto.name,
            precio: producto.priceUnit,
            ...opciones,
        });
        agregarBtn.textContent = "Agregado ✓";
        setTimeout(() => { agregarBtn.textContent = "Agregar al carrito"; }, 1200);
        return;
    }

    const pedir = e.target.closest(".order-btn");
    if (pedir) {
        const opciones = leerOpciones(producto);
        if (!opciones) {
            e.preventDefault();
            return;
        }
        let texto = "Hola, quiero pedir: " + producto.name;
        if (opciones.color) texto += " - Color " + opciones.color;
        if (opciones.talla) texto += " - Talla " + opciones.talla;
        pedir.href = "https://wa.me/" + document.body.dataset.wa +
            "?text=" + encodeURIComponent(texto);
    }
});

// ---------- Al cargar ----------
pintarCarrito();
cargarProductos();
