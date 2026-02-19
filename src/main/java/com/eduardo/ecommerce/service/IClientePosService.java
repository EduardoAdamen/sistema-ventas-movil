package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface IClientePosService {

    /**
     * Registrar un nuevo cliente POS
     */
    ClientePosDto registerPosClient(ClientePosRegistrationDto registrationDto, String creadoPor);

    /**
     * Listar clientes POS con filtros avanzados
     *
     * @param pageable Paginación
     * @param searchTerm Término de búsqueda (nombre, apellido, teléfono, RFC)
     * @param dateFilter Filtro por fecha (HOY, SEMANA, MES)
     * @param categoriaId Filtro por categoría de cliente
     * @param activo Filtro por estado activo/inactivo
     * @param esFrecuente Filtro por clientes frecuentes
     * @param tieneDatosFiscales Filtro por clientes con/sin datos fiscales
     * @return Página de clientes POS
     */
    Page<ClientePosDto> listAllPos(
            Pageable pageable,
            String searchTerm,
            String dateFilter,
            Integer categoriaId,
            Boolean activo,
            Boolean esFrecuente,
            Boolean tieneDatosFiscales
    );

    /**
     * Obtener detalle completo
     */
    ClientePosDetalleDto findPosDetalleById(Integer id);

    /**
     * Actualizar cliente
     */
    ClientePosDto updatePosClient(Integer id, ClientePosUpdateDto updateDto, String actualizadoPor);

    /**
     * Eliminar físicamente (Solo si no tiene ventas)
     */
    void deletePosClient(Integer id);

    /**
     * Toggle para cliente frecuente
     */
    ClientePosDto toggleClienteFrecuente(Integer id, boolean esFrecuente);

    /**
     * Activar o Desactivar cliente (Borrado lógico)
     */
    ClientePosDto toggleClienteActivo(Integer id, boolean activo);

    /**
     * Asignación masiva de UNA categoría a múltiples clientes.
     * Al asignar una nueva, se reemplaza la anterior automáticamente.
     * @param clienteIds Lista de clientes
     * @param categoriaId ID de la categoría única a asignar
     */
    void assignCategoryToClients(List<Integer> clienteIds, Integer categoriaId);

    /**
     * Obtener catálogo de categorías para el select del frontend
     */
    List<CategoriaClienteDto> getAllCategorias();

    /**
     * Estadísticas del dashboard POS
     */
    ClientePosStatsSummaryDto getPosStatsSummary();

    boolean existsById(Integer id);

    /**
     * Activar o desactivar múltiples clientes a la vez
     */
    void bulkToggleClientes(List<Integer> clienteIds, Boolean activo);
}