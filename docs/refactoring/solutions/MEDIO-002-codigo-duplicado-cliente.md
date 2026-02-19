# 🟢 MEDIO #002: Extraer Utility para obtenerClienteIdDesdeAuth

## Problema
```java
// Código duplicado en CarritoController y ReseniaController
private Integer obtenerClienteIdDesdeAuth(Authentication authentication) {
    String email = authentication.getName();
    Cliente cliente = clienteRepository.findByUsuario_Email(email)
            .orElseThrow(() -> new ResourceNotFoundException("..."));
    return cliente.getId();
}
```

## Solución

### 1. Crear SecurityUtils
```java
package com.eduardo.ecommerce.security;

import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.entity.Cliente;
import com.eduardo.ecommerce.repository.ClienteRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class SecurityUtils {

    private final ClienteRepository clienteRepository;

    public SecurityUtils(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    /**
     * Obtiene el ID del cliente asociado al usuario autenticado.
     * @throws ResourceNotFoundException si no existe perfil de cliente
     */
    public Integer getClienteIdFromAuth(Authentication authentication) {
        String email = authentication.getName();
        return clienteRepository.findByUsuario_Email(email)
                .map(Cliente::getId)
                .orElseThrow(() -> new ResourceNotFoundException(
                    "No se encontró un perfil de cliente para el usuario actual."
                ));
    }

    /**
     * Obtiene la entidad Cliente completa del usuario autenticado.
     */
    public Cliente getClienteFromAuth(Authentication authentication) {
        String email = authentication.getName();
        return clienteRepository.findByUsuario_Email(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                    "No se encontró un perfil de cliente para el usuario actual."
                ));
    }

    /**
     * Obtiene el email del usuario autenticado.
     */
    public String getEmailFromAuth(Authentication authentication) {
        return authentication.getName();
    }
}
```

### 2. Refactorizar Controllers
```java
// CarritoController.java
@RestController
@RequestMapping("/api/v1/carrito")
@PreAuthorize("hasRole('USER')")
public class CarritoController {

    private final ICarritoService carritoService;
    private final SecurityUtils securityUtils; // Inyectar

    public CarritoController(ICarritoService carritoService, SecurityUtils securityUtils) {
        this.carritoService = carritoService;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<MensajeResponse> getCarrito(Authentication authentication) {
        Integer clienteId = securityUtils.getClienteIdFromAuth(authentication);
        // ... resto igual
    }

    // Eliminar método privado obtenerClienteIdDesdeAuth
}

// ReseniaController.java - mismo cambio
```

## Beneficios
- DRY: Código no duplicado
- Single Responsibility: Controllers no conocen lógica de autenticación
- Testeable: Se puede mockear SecurityUtils fácilmente

## Estimación: 1 hora

