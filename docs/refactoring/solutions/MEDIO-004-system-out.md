# 🟢 MEDIO #004: Uso de System.out.println

## Problema
```java
// FileStorageServiceImpl.java:66
System.err.println("Error al eliminar archivo: " + fileUrl + " - " + e.getMessage());
// ❌ Debería usar SLF4J Logger
```

## Impacto
- Sin formato estándar de logs
- No se captura en archivos de log
- No tiene nivel de severidad
- Difícil de filtrar en producción

---

## Solución

### Reemplazar por SLF4J Logger

```java
// FileStorageServiceImpl.java
package com.eduardo.ecommerce.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
// ...otros imports

@Slf4j // ✅ Agrega Logger automáticamente
@Service
public class FileStorageServiceImpl implements FileStorageService {

    // ❌ ANTES
    // System.err.println("Error al eliminar archivo: " + fileUrl + " - " + e.getMessage());

    // ✅ DESPUÉS
    public void deleteFile(String fileUrl) {
        try {
            Path filePath = Paths.get(uploadDir).resolve(fileUrl).normalize();
            Files.deleteIfExists(filePath);
            log.info("Archivo eliminado exitosamente: {}", fileUrl);
        } catch (IOException e) {
            log.error("Error al eliminar archivo: {} - {}", fileUrl, e.getMessage(), e);
            // Opcionalmente lanzar excepción o continuar
        }
    }
}
```

---

## Búsqueda de Otros System.out/err

```bash
# Buscar todas las ocurrencias
grep -rn "System.out" src/main/java/
grep -rn "System.err" src/main/java/
grep -rn "printStackTrace" src/main/java/
```

### Patrón de Reemplazo

| Código Actual | Reemplazo |
|---------------|-----------|
| `System.out.println("mensaje")` | `log.info("mensaje")` |
| `System.err.println("error")` | `log.error("error")` |
| `e.printStackTrace()` | `log.error("Error", e)` |

---

## Pasos de Implementación

1. [ ] Agregar `@Slf4j` a las clases afectadas
2. [ ] Reemplazar System.out por log.info/debug
3. [ ] Reemplazar System.err por log.error/warn
4. [ ] Reemplazar printStackTrace por log.error("msg", e)
5. [ ] Verificar que no hay System.out en producción

---

## Estimación: 0.5 horas

