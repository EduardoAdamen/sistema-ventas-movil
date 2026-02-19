# 🟢 MEDIO #006: Tests Unitarios Mínimos

## Problema
```java
// Solo existe test de contexto básico
// PrimerapiApplicationTests.java
@SpringBootTest
class PrimerapiApplicationTests {
    @Test
    void contextLoads() {
    }
}
// ❌ No hay tests para: Controllers, Services, Repositories, Seguridad
```

## Impacto
- Sin garantía de funcionamiento correcto
- Difícil refactorizar con confianza
- Bugs descubiertos tarde (en producción)
- Sin documentación viva del comportamiento esperado

---

## Solución: Estrategia de Testing

### 1. Estructura de Tests Recomendada

```
src/test/java/com/eduardo/ecommerce/
├── controller/
│   ├── AuthControllerTest.java
│   ├── ProductoControllerTest.java
│   ├── PedidoControllerTest.java
│   └── CarritoControllerTest.java
├── service/
│   ├── UsuarioServiceTest.java
│   ├── ProductoServiceTest.java
│   ├── PedidoServiceTest.java
│   └── CarritoServiceTest.java
├── repository/
│   ├── ProductoRepositoryTest.java
│   └── PedidoRepositoryTest.java
├── security/
│   └── SecurityConfigTest.java
└── integration/
    └── PedidoFlowIntegrationTest.java
```

### 2. Test de Controller (Ejemplo)

```java
// AuthControllerTest.java
package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.model.dto.LoginRequestDto;
import com.eduardo.ecommerce.service.AuthService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockbean.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;

    @Test
    void login_ConCredencialesValidas_DebeRetornarToken() throws Exception {
        // Arrange
        LoginRequestDto request = new LoginRequestDto("test@test.com", "password123");
        when(authService.login(any())).thenReturn("jwt-token-123");

        // Act & Assert
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").value("jwt-token-123"));
    }

    @Test
    void login_ConEmailInvalido_DebeRetornar400() throws Exception {
        // Arrange
        LoginRequestDto request = new LoginRequestDto("invalid-email", "password123");

        // Act & Assert
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void login_SinPassword_DebeRetornar400() throws Exception {
        // Arrange
        String requestJson = "{\"email\":\"test@test.com\"}";

        // Act & Assert
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestJson))
            .andExpect(status().isBadRequest());
    }
}
```

### 3. Test de Service (Ejemplo)

```java
// ProductoServiceTest.java
package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.ProductoDto;
import com.eduardo.ecommerce.model.entity.Producto;
import com.eduardo.ecommerce.repository.ProductoRepository;
import com.eduardo.ecommerce.service.impl.ProductoServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private ProductoServiceImpl productoService;

    private Producto productoMock;

    @BeforeEach
    void setUp() {
        productoMock = new Producto();
        productoMock.setId(1);
        productoMock.setNombre("Producto Test");
        productoMock.setPrecio(new BigDecimal("100.00"));
        productoMock.setStock(10);
    }

    @Test
    void findById_ProductoExiste_DebeRetornarProducto() {
        // Arrange
        when(productoRepository.findById(1)).thenReturn(Optional.of(productoMock));

        // Act
        ProductoDto result = productoService.findById(1);

        // Assert
        assertThat(result).isNotNull();
        assertThat(result.getNombre()).isEqualTo("Producto Test");
        assertThat(result.getPrecio()).isEqualByComparingTo(new BigDecimal("100.00"));
    }

    @Test
    void findById_ProductoNoExiste_DebeLanzarException() {
        // Arrange
        when(productoRepository.findById(999)).thenReturn(Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> productoService.findById(999))
            .isInstanceOf(ResourceNotFoundException.class)
            .hasMessageContaining("Producto no encontrado");
    }

    @Test
    void create_ProductoValido_DebeGuardarYRetornar() {
        // Arrange
        ProductoDto dto = new ProductoDto();
        dto.setNombre("Nuevo Producto");
        dto.setPrecio(new BigDecimal("50.00"));
        dto.setStock(20);

        when(productoRepository.save(any(Producto.class))).thenReturn(productoMock);

        // Act
        ProductoDto result = productoService.create(dto);

        // Assert
        assertThat(result).isNotNull();
        verify(productoRepository, times(1)).save(any(Producto.class));
    }

    @Test
    void actualizarStock_StockSuficiente_DebeActualizar() {
        // Arrange
        when(productoRepository.findById(1)).thenReturn(Optional.of(productoMock));
        when(productoRepository.save(any(Producto.class))).thenReturn(productoMock);

        // Act
        productoService.actualizarStock(1, -5);

        // Assert
        verify(productoRepository).save(argThat(p -> p.getStock() == 5));
    }
}
```

### 4. Test de Repository (Ejemplo)

```java
// ProductoRepositoryTest.java
package com.eduardo.ecommerce.repository;

import com.eduardo.ecommerce.model.entity.Categoria;
import com.eduardo.ecommerce.model.entity.Producto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ProductoRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ProductoRepository productoRepository;

    @Test
    void findByActivoTrue_DebeRetornarSoloActivos() {
        // Arrange
        Categoria categoria = new Categoria();
        categoria.setNombre("Test");
        entityManager.persist(categoria);

        Producto activo = crearProducto("Activo", true, categoria);
        Producto inactivo = crearProducto("Inactivo", false, categoria);
        entityManager.persist(activo);
        entityManager.persist(inactivo);
        entityManager.flush();

        // Act
        Page<Producto> result = productoRepository.findByActivoTrue(PageRequest.of(0, 10));

        // Assert
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0).getNombre()).isEqualTo("Activo");
    }

    @Test
    void findByCategoriaId_DebeRetornarProductosDeCategoria() {
        // Arrange
        Categoria cat1 = new Categoria();
        cat1.setNombre("Categoria 1");
        entityManager.persist(cat1);

        Producto p1 = crearProducto("Producto 1", true, cat1);
        Producto p2 = crearProducto("Producto 2", true, cat1);
        entityManager.persist(p1);
        entityManager.persist(p2);
        entityManager.flush();

        // Act
        List<Producto> result = productoRepository.findByCategoriaId(cat1.getId());

        // Assert
        assertThat(result).hasSize(2);
    }

    private Producto crearProducto(String nombre, boolean activo, Categoria categoria) {
        Producto p = new Producto();
        p.setNombre(nombre);
        p.setPrecio(new BigDecimal("10.00"));
        p.setStock(10);
        p.setActivo(activo);
        p.setCategoria(categoria);
        return p;
    }
}
```

### 5. Test de Seguridad (Ejemplo)

```java
// SecurityConfigTest.java
package com.eduardo.ecommerce.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void endpointPublico_DebePermitirAccesoSinAuth() throws Exception {
        mockMvc.perform(get("/api/v1/productos"))
            .andExpect(status().isOk());
    }

    @Test
    void endpointProtegido_SinAuth_DebeRetornar401() throws Exception {
        mockMvc.perform(get("/api/v1/pedidos"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void endpointAdmin_ConRolUser_DebeRetornar403() throws Exception {
        // Con token de usuario normal intentar acceder a endpoint admin
        mockMvc.perform(get("/api/v1/admin/usuarios")
                .header("Authorization", "Bearer " + getUserToken()))
            .andExpect(status().isForbidden());
    }

    private String getUserToken() {
        // Generar token de prueba con rol USER
        return "test-token";
    }
}
```

### 6. Test de Integración (Ejemplo)

```java
// PedidoFlowIntegrationTest.java
package com.eduardo.ecommerce.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PedidoFlowIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void flujoCompletoDePedido_DebeCompletarseExitosamente() {
        String baseUrl = "http://localhost:" + port;

        // 1. Login
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        
        String loginJson = "{\"email\":\"test@test.com\",\"password\":\"password\"}";
        ResponseEntity<String> loginResponse = restTemplate.postForEntity(
            baseUrl + "/api/v1/auth/login", 
            new HttpEntity<>(loginJson, headers),
            String.class
        );
        assertThat(loginResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        // 2. Agregar al carrito
        // 3. Crear pedido
        // 4. Verificar estado
        // ...
    }
}
```

---

## Dependencias de Testing (pom.xml)

```xml
<!-- Ya deberían estar incluidas con spring-boot-starter-test -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-test</artifactId>
    <scope>test</scope>
</dependency>

<!-- Para tests de seguridad -->
<dependency>
    <groupId>org.springframework.security</groupId>
    <artifactId>spring-security-test</artifactId>
    <scope>test</scope>
</dependency>
```

---

## Cobertura Mínima Recomendada

| Componente | Cobertura Objetivo |
|------------|-------------------|
| Services | 80% |
| Controllers | 70% |
| Repositories | 50% |
| Security | 70% |
| **Total** | **60%** |

---

## Pasos de Implementación (Incremental)

### Fase 1: Tests Críticos (4 horas)
1. [ ] AuthControllerTest
2. [ ] PedidoServiceTest
3. [ ] SecurityConfigTest

### Fase 2: Tests de Negocio (4 horas)
4. [ ] CarritoServiceTest
5. [ ] ProductoServiceTest
6. [ ] ClienteServiceTest

### Fase 3: Tests de Repositorios (2 horas)
7. [ ] ProductoRepositoryTest
8. [ ] PedidoRepositoryTest

### Fase 4: Tests de Integración (2+ horas)
9. [ ] Flujo completo de pedido
10. [ ] Flujo de autenticación

---

## Estimación Total: 8+ horas (proceso continuo)

