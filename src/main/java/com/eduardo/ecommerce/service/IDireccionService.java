package com.eduardo.ecommerce.service;

import com.eduardo.ecommerce.model.dto.DireccionDto;
import com.eduardo.ecommerce.model.entity.Direccion;
import org.springframework.security.core.Authentication;

import java.util.List;

public interface IDireccionService {

    /**
     * Obtiene todas las direcciones del usuario autenticado.
     * @param authentication Contiene la información del usuario principal.
     * @return Lista de DTOs de las direcciones encontradas.
     */
    List<DireccionDto> listByAuth(Authentication authentication);

    /**
     * Guarda una nueva dirección o actualiza una existente para el usuario autenticado.
     * @param direccionDto DTO con los datos de la dirección.
     * @param authentication Contiene la información del usuario principal.
     * @return DTO de la dirección guardada.
     */
    DireccionDto save(DireccionDto direccionDto, Authentication authentication);

    /**
     * Busca una dirección por su ID, asegurando que pertenece al usuario autenticado.
     * @param id ID de la dirección a buscar.
     * @param authentication Contiene la información del usuario principal.
     * @return DTO de la dirección encontrada.
     * @throws com.eduardo.ecommerce.exception.ResourceNotFoundException si no se encuentra o no pertenece al usuario.
     */
    DireccionDto findByIdAndAuth(Integer id, Authentication authentication);

    /**
     * Elimina una dirección por su ID, asegurando que pertenece al usuario autenticado.
     * @param id ID de la dirección a eliminar.
     * @param authentication Contiene la información del usuario principal.
     */
    void deleteByIdAndAuth(Integer id, Authentication authentication);

    /**
     * Método de soporte interno para buscar la entidad.
     * Este método NO debe ser expuesto directamente sin un chequeo de seguridad.
     * @param id ID de la dirección.
     * @return La entidad Direccion.
     */
    Direccion findEntityById(Integer id);
}