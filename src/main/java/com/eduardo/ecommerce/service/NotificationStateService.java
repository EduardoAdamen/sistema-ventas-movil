package com.eduardo.ecommerce.service;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Servicio ligero que guarda el estado de "última vez visto" por usuario.
 * En producción cambia esto por persistencia (tabla DB) o Redis para multi-instance.
 */
@Service
public class NotificationStateService {

    public static class State {
        public Instant lastCheckedClientes = null;
        public Instant lastCheckedPedidosOnline = null;
        public Instant lastCheckedPedidosPOS = null;
    }

    // key = username (authentication.getName())
    private final Map<String, State> states = new ConcurrentHashMap<>();

    public State getStateForUser(String username) {
        return states.computeIfAbsent(username, k -> new State());
    }

    public void markClientesRead(String username, Instant when) {
        State s = getStateForUser(username);
        s.lastCheckedClientes = when;
    }

    public void markPedidosOnlineRead(String username, Instant when) {
        State s = getStateForUser(username);
        s.lastCheckedPedidosOnline = when;
    }

    public void markPedidosPOSRead(String username, Instant when) {
        State s = getStateForUser(username);
        s.lastCheckedPedidosPOS = when;
    }
}
