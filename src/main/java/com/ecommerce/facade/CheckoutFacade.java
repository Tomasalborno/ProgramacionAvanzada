package com.ecommerce.facade;

import com.ecommerce.builder.OrdenBuilder;
import com.ecommerce.dao.OrdenDAO;
import com.ecommerce.dao.TransaccionManager;
import com.ecommerce.exception.*;
import com.ecommerce.model.*;
import com.ecommerce.service.CarritoService;
import com.ecommerce.service.InventarioService;
import com.ecommerce.strategy.ProcesadorPagoBase;
import com.ecommerce.strategy.ProcesadorPagoFactory;
import com.ecommerce.util.Autorizacion;

/**
 * Patrón Facade: una sola operación (finalizarCompra) que coordina el carrito, el stock, el pago,
 * la orden y el envío. La interfaz de usuario no necesita conocer ninguno de esos pasos.
 *
 * Flujo: validar carrito -> armar orden (Builder) -> cobrar (Strategy) -> en una transacción:
 * guardar orden, descontar stock y vaciar carrito. Si el pago es rechazado no se modifica nada.
 */
public class CheckoutFacade {

    private final CarritoService carritoService;
    private final InventarioService inventario;
    private final OrdenDAO ordenDAO;
    private final TransaccionManager transaccion;

    public CheckoutFacade(CarritoService carritoService, InventarioService inventario,
                          OrdenDAO ordenDAO, TransaccionManager transaccion) {
        this.carritoService = carritoService;
        this.inventario = inventario;
        this.ordenDAO = ordenDAO;
        this.transaccion = transaccion;
    }

    /**
     * @param datosEnvio datos del envío (se ignoran si todo el carrito es digital)
     * @param datoPago   número de tarjeta, CBU o cuenta de billetera según el medio (no se usa en contra entrega)
     */
    public Orden finalizarCompra(Usuario actor, DatosEnvio datosEnvio, MedioPago medio, String datoPago)
            throws EcommerceException {
        Autorizacion.requerir(actor, Permiso.REALIZAR_COMPRAS);

        // 1. El carrito debe tener productos y stock suficiente
        Carrito carrito = carritoService.validarParaCheckout(actor);

        // 2. Estrategia de pago (Factory + Strategy)
        ProcesadorPagoBase procesador = ProcesadorPagoFactory.crear(medio, datoPago);

        // 3. Construcción y validación de la orden (Builder), antes de cobrar nada
        OrdenBuilder builder = new OrdenBuilder().cliente(actor).desdeCarrito(carrito);
        if (builder.requiereEnvio()) {
            builder.envio(datosEnvio);
            if (datosEnvio != null && !procesador.admiteEnvio(datosEnvio.tipo())) {
                throw new DatosInvalidosException(medio + " no está disponible para " + datosEnvio.tipo() + ".");
            }
        } else if (medio.isCobraAlEntregar()) {
            throw new DatosInvalidosException("El pago contra entrega requiere un envío físico.");
        }
        Orden orden = builder.build();
        orden.cambiarEstado(EstadoOrden.PENDIENTE_PAGO, "Esperando pago (" + medio + ")");

        // 4. Cobro: cada medio aplica su propia lógica (polimorfismo)
        if (!procesador.procesarPago(orden.getTotal())) {
            throw new PagoRechazadoException(String.format(
                    "El pago de $%.2f fue rechazado (%s). No se generó la orden ni se descontó stock.",
                    orden.getTotal(), medio));
        }
        orden.setPago(new Pago(medio, orden.getTotal(), procesador.getEstadoPagoInicial(),
                procesador.getReferenciaEnmascarada()));
        if (procesador.liberaPedidoInmediatamente()) {
            orden.liberarPorPago("Pago registrado (" + medio + ")");
        }

        // 5. Persistencia atómica: orden + stock + carrito
        return transaccion.ejecutar(() -> {
            ordenDAO.guardar(orden); // asigna el número de orden
            for (ItemOrden item : orden.getItems()) {
                inventario.egresoPorVenta(item.codigo(), item.cantidad(), "orden #" + orden.getNumero());
            }
            carritoService.vaciar(actor);
            return orden;
        });
    }
}
