package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.ClienteDetalleDto;
import com.eduardo.ecommerce.model.dto.ClienteDto;
import com.eduardo.ecommerce.model.dto.ClienteStatsSummaryDto;
// 1. IMPORTAR EL NUEVO DTO
import com.eduardo.ecommerce.model.dto.ClienteOnlineStatsSummaryDto;
import com.eduardo.ecommerce.model.entity.Cliente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface IClienteService {

    Page<ClienteDto> listAll(Pageable pageable, String searchTerm, String channel, String filter);



    ClienteDto findById(Integer id);

    // Para detalle con historial de pedidos
    ClienteDetalleDto findDetalleById(Integer id);

    Cliente findEntityById(Integer id);

    ClienteDto save(ClienteDto clienteDto);

    Cliente save(Cliente cliente);

    void delete(Cliente cliente);

    ClienteDto toggleStatus(Integer id, boolean enable);

    /**
     * @deprecated Usar getOnlineStatsSummary() para el controlador de online
     * o un nuevo método de dashboard para estadísticas generales.
     */
    @Deprecated
    ClienteStatsSummaryDto getStatsSummary();

    /**
     * 2. AÑADIR EL NUEVO MÉTODO
     * Obtiene solo las estadísticas para clientes ONLINE.
     */
    ClienteOnlineStatsSummaryDto getOnlineStatsSummary();

    boolean existsById(Integer id);

    ClienteDetalleDto obtenerDetalleCliente(Integer clienteId);


}