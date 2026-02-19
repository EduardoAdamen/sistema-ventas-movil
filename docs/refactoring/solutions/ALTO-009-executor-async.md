# 🟡 ALTO #009: Configurar Executor para Tareas Async

## Problema
```java
CompletableFuture.runAsync(() -> {
    // Usa ForkJoinPool.commonPool() - compartido con toda la JVM
    // Puede causar thread starvation
});
```

## Solución

### 1. Crear AsyncConfig
```java
package com.eduardo.ecommerce.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
@EnableAsync
public class AsyncConfig {

    /**
     * Executor para tareas de email y notificaciones
     */
    @Bean(name = "emailExecutor")
    public Executor emailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(5);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("Email-");
        executor.setRejectedExecutionHandler((r, e) -> {
            // Log cuando la cola está llena
            System.err.println("Email task rejected - queue full");
        });
        executor.initialize();
        return executor;
    }

    /**
     * Executor para tareas de auditoría y logging
     */
    @Bean(name = "auditExecutor")
    public Executor auditExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(3);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("Audit-");
        executor.initialize();
        return executor;
    }

    /**
     * Executor general para CompletableFuture
     */
    @Bean(name = "asyncExecutor")
    public Executor asyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("Async-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();
        return executor;
    }
}
```

### 2. Usar en Services con @Async
```java
@Service
public class EmailServiceImpl implements IEmailService {

    @Async("emailExecutor")
    @Override
    public void sendOrderConfirmationEmail(String to, Pedido pedido) {
        // Ahora usa el executor dedicado
    }
}
```

### 3. Usar con CompletableFuture
```java
@Service
public class PedidoServiceImpl implements IPedidoService {

    @Autowired
    @Qualifier("asyncExecutor")
    private Executor asyncExecutor;

    public void someMethod() {
        CompletableFuture.runAsync(() -> {
            // Tarea async
        }, asyncExecutor); // Especificar executor
    }
}
```

### 4. Monitoreo
```properties
# application.properties
logging.level.org.springframework.scheduling=DEBUG
```

## Estimación: 2 horas

