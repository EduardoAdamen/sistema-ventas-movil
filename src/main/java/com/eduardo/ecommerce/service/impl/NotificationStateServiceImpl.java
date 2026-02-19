package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.model.entity.NotificationState;
import com.eduardo.ecommerce.repository.NotificationStateRepository;
import com.eduardo.ecommerce.service.INotificationStateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationStateServiceImpl implements INotificationStateService {

    private final NotificationStateRepository repository;

    @Override
    @Transactional(readOnly = true)
    public State getStateForUser(String username) {
        return repository.findByUsername(username)
                .map(ns -> new State(ns.getLastCheckedClientes(), ns.getLastCheckedPedidosOnline(), ns.getLastCheckedPedidosPOS()))
                .orElse(new State(null, null, null));
    }

    @Override
    @Transactional
    public void markClientesRead(String username, Instant when) {
        NotificationState ns = repository.findByUsername(username)
                .orElseGet(() -> {
                    NotificationState created = NotificationState.builder()
                            .username(username)
                            .build();
                    return created;
                });
        ns.setLastCheckedClientes(when);
        repository.save(ns);
        log.debug("markClientesRead: user={} when={}", username, when);
    }

    @Override
    @Transactional
    public void markPedidosOnlineRead(String username, Instant when) {
        NotificationState ns = repository.findByUsername(username)
                .orElseGet(() -> NotificationState.builder().username(username).build());
        ns.setLastCheckedPedidosOnline(when);
        repository.save(ns);
        log.debug("markPedidosOnlineRead: user={} when={}", username, when);
    }

    @Override
    @Transactional
    public void markPedidosPOSRead(String username, Instant when) {
        NotificationState ns = repository.findByUsername(username)
                .orElseGet(() -> NotificationState.builder().username(username).build());
        ns.setLastCheckedPedidosPOS(when);
        repository.save(ns);
        log.debug("markPedidosPOSRead: user={} when={}", username, when);
    }

    @Override
    @Transactional
    public void deleteStateForUser(String username) {
        repository.findByUsername(username).ifPresent(repository::delete);
        log.debug("Deleted notification state for user={}", username);
    }
}
