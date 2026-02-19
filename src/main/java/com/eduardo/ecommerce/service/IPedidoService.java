package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.PedidoRequestDto;
import com.eduardo.ecommerce.model.dto.PedidoResponseDto;
import com.eduardo.ecommerce.model.dto.PosRequestDto;
import com.eduardo.ecommerce.model.entity.Pedido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;

public interface IPedidoService {

    /**
     * Crear pedido ONLINE (requiere dirección obligatoria)
     */
    PedidoResponseDto crearPedido(Authentication authentication, PedidoRequestDto pedidoRequestDto);

    /**
     * Registrar venta POS (dirección opcional)
     */
    PedidoResponseDto registrarVentaPos(PosRequestDto posRequestDto);

    /**
     * Listar todos los pedidos con filtros
     */
    Page<PedidoResponseDto> listAll(Pageable pageable, String searchTerm, String status, String channel);

    /**
     * Listar pedidos del cliente autenticado
     */
    Page<PedidoResponseDto> listByClienteAuth(Authentication authentication, Pageable pageable);

    /**
     * Obtener pedido por ID (solo si pertenece al cliente autenticado)
     */
    PedidoResponseDto findDtoByIdAndAuth(Integer id, Authentication authentication);

    /**
     * Obtener pedido por ID (sin validación de cliente - uso administrativo)
     */
    PedidoResponseDto findDtoById(Integer id);

    /**
     * Obtener entidad Pedido por ID
     */
    Pedido findById(Integer id);

    /**
     * Actualizar estado del pedido (básico - sin auditoría completa)
     */
    PedidoResponseDto actualizarEstado(Integer id, String nuevoEstado);

    /**
     * ✅ ALTO-012 FIX: Actualizar estado del pedido con auditoría completa
     */
    PedidoResponseDto actualizarEstado(Integer id, String nuevoEstado,
                                       Authentication auth,
                                       jakarta.servlet.http.HttpServletRequest request);
}