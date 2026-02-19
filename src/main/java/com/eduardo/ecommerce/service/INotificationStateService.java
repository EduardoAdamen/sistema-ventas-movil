package com.eduardo.ecommerce.service;

import java.time.Instant;

public interface INotificationStateService {

    /**
     * Contenedor simple del estado del usuario que usa NotificationService.
     */
    class State {
        public final Instant lastCheckedClientes;
        public final Instant lastCheckedPedidosOnline;
        public final Instant lastCheckedPedidosPOS;

        public State(Instant lastCheckedClientes, Instant lastCheckedPedidosOnline, Instant lastCheckedPedidosPOS) {
            this.lastCheckedClientes = lastCheckedClientes;
            this.lastCheckedPedidosOnline = lastCheckedPedidosOnline;
            this.lastCheckedPedidosPOS = lastCheckedPedidosPOS;
        }
    }

    /**
     * Retorna el estado (posiblemente con null timestamps) del usuario.
     */
    State getStateForUser(String username);

    /**
     * Marca la categoría "clientes" como leída en el instante dado.
     */
    void markClientesRead(String username, Instant when);

    void markPedidosOnlineRead(String username, Instant when);

    void markPedidosPOSRead(String username, Instant when);

    /**
     * (opcional) Borra el estado de un usuario - utilidad en tests o al eliminar admin.
     */
    void deleteStateForUser(String username);
}
