package com.eduardo.ecommerce.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

/**
 * ✅ ALTO-009 FIX: Configuración de executors específicos para tareas asíncronas
 *
 * Reemplaza el uso del ForkJoinPool.commonPool() por executors dedicados
 * para evitar thread starvation y mejorar el control sobre las tareas async.
 */
@Configuration
@EnableAsync
public class AsyncConfig {

    private static final Logger log = LoggerFactory.getLogger(AsyncConfig.class);

    /**
     * ✅ Executor dedicado para tareas de email y notificaciones
     *
     * Configurado para manejar envíos de email que pueden ser lentos
     * pero no críticos para el flujo principal.
     */
    @Bean(name = "emailExecutor")
    public Executor emailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // Configuración optimizada para I/O bound tasks (emails)
        executor.setCorePoolSize(2);           // 2 threads siempre activos
        executor.setMaxPoolSize(5);            // Máximo 5 threads concurrentes
        executor.setQueueCapacity(100);        // Cola para 100 emails pendientes
        executor.setThreadNamePrefix("Email-");
        executor.setKeepAliveSeconds(60);      // Mantener threads extra por 60s

        // Handler personalizado para cuando la cola esté llena
        executor.setRejectedExecutionHandler((runnable, threadPoolExecutor) -> {
            log.error("❌ Email task rejected - Queue full! Active: {}, Queue: {}",
                     threadPoolExecutor.getActiveCount(),
                     threadPoolExecutor.getQueue().size());

            // Estrategia: intentar ejecutar en el thread actual como fallback
            try {
                runnable.run();
                log.warn("⚠️ Email task executed in caller thread as fallback");
            } catch (Exception e) {
                log.error("💥 Failed to execute email task even in caller thread", e);
                throw new RejectedExecutionException("Email executor overloaded", e);
            }
        });

        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();

        log.info("✅ Email Executor initialized - Core: {}, Max: {}, Queue: {}",
                executor.getCorePoolSize(), executor.getMaxPoolSize(), executor.getQueueCapacity());

        return executor;
    }

    /**
     * ✅ Executor dedicado para tareas de auditoría y logging
     *
     * Configurado para ser más conservador ya que las tareas de auditoría
     * son importantes pero no deben impactar performance.
     */
    @Bean(name = "auditExecutor")
    public Executor auditExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // Configuración conservadora para auditoría
        executor.setCorePoolSize(1);           // 1 thread principal para auditoría
        executor.setMaxPoolSize(3);            // Máximo 3 threads si hay picos
        executor.setQueueCapacity(500);        // Cola grande para logs de auditoría
        executor.setThreadNamePrefix("Audit-");
        executor.setKeepAliveSeconds(120);     // Mantener threads extra por 2 minutos

        // Handler para overflow de auditoría
        executor.setRejectedExecutionHandler((runnable, threadPoolExecutor) -> {
            log.warn("⚠️ Audit task rejected - Queue full! Dropping audit task to avoid blocking");
            // Para auditoría, es mejor perder un log que bloquear el sistema
        });

        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60); // Más tiempo para completar auditoría
        executor.initialize();

        log.info("✅ Audit Executor initialized - Core: {}, Max: {}, Queue: {}",
                executor.getCorePoolSize(), executor.getMaxPoolSize(), executor.getQueueCapacity());

        return executor;
    }

    /**
     * ✅ Executor general para CompletableFuture y tareas async generales
     *
     * Configurado para ser versátil y manejar diferentes tipos de tareas
     * asíncronas del sistema.
     */
    @Bean(name = "asyncExecutor")
    public Executor asyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // Configuración balanceada para uso general
        executor.setCorePoolSize(4);           // 4 threads base (buen balance)
        executor.setMaxPoolSize(10);           // Máximo 10 threads concurrentes
        executor.setQueueCapacity(200);        // Cola mediana para tareas generales
        executor.setThreadNamePrefix("Async-");
        executor.setKeepAliveSeconds(60);

        // Handler balanceado
        executor.setRejectedExecutionHandler((runnable, threadPoolExecutor) -> {
            log.error("❌ Async task rejected - Queue full! Active: {}, Queue: {}",
                     threadPoolExecutor.getActiveCount(),
                     threadPoolExecutor.getQueue().size());

            // Para tareas generales, usar CallerRunsPolicy (ejecutar en thread actual)
            runnable.run();
            log.warn("⚠️ Async task executed in caller thread due to overflow");
        });

        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(30);
        executor.initialize();

        log.info("✅ Async Executor initialized - Core: {}, Max: {}, Queue: {}",
                executor.getCorePoolSize(), executor.getMaxPoolSize(), executor.getQueueCapacity());

        return executor;
    }

    /**
     * ✅ Executor dedicado para operaciones de caché y limpieza
     *
     * Configurado para tareas de mantenimiento que deben ejecutarse
     * pero no son críticas para el funcionamiento.
     */
    @Bean(name = "maintenanceExecutor")
    public Executor maintenanceExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();

        // Configuración mínima para mantenimiento
        executor.setCorePoolSize(1);           // 1 thread para mantenimiento
        executor.setMaxPoolSize(2);            // Máximo 2 threads
        executor.setQueueCapacity(50);         // Cola pequeña
        executor.setThreadNamePrefix("Maintenance-");
        executor.setKeepAliveSeconds(300);     // 5 minutos para threads extra

        // Handler que descarta tareas de mantenimiento si hay overflow
        executor.setRejectedExecutionHandler((runnable, threadPoolExecutor) -> {
            log.debug("🔧 Maintenance task rejected - Queue full, discarding task");
            // Las tareas de mantenimiento pueden descartarse sin problemas
        });

        executor.setWaitForTasksToCompleteOnShutdown(false); // No esperar mantenimiento
        executor.setAwaitTerminationSeconds(10);
        executor.initialize();

        log.info("✅ Maintenance Executor initialized - Core: {}, Max: {}, Queue: {}",
                executor.getCorePoolSize(), executor.getMaxPoolSize(), executor.getQueueCapacity());

        return executor;
    }
}
