package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.repository.CodigoDescuentoRepository;
import com.eduardo.ecommerce.model.dto.CodigoDescuentoDto;
import com.eduardo.ecommerce.model.entity.CodigoDescuento;
import com.eduardo.ecommerce.service.ICodigoDescuentoService;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true) // ✅ Por defecto, todos los métodos son de solo lectura
public class CodigoDescuentoServiceImpl implements ICodigoDescuentoService {

    private final CodigoDescuentoRepository codigoDescuentoRepository;

    public CodigoDescuentoServiceImpl(CodigoDescuentoRepository codigoDescuentoRepository) {
        this.codigoDescuentoRepository = codigoDescuentoRepository;
    }

    // Método auxiliar de mapeo (Para no repetir código)
    private CodigoDescuentoDto mapToDto(CodigoDescuento entidad) {
        return CodigoDescuentoDto.builder()
                .id(entidad.getId())
                .codigo(entidad.getCodigo())
                .porcentajeDescuento(entidad.getPorcentajeDescuento())
                .fechaExpiracion(entidad.getFechaExpiracion())
                .build();
    }

    // ====================================================================
    // MÉTODOS DE LECTURA (Devuelven DTOs)
    // ====================================================================

    @Transactional(readOnly = true)
    @Override
    public Page<CodigoDescuentoDto> listAll(Pageable pageable) { // <-- CORREGIDO: Retorna Page<DTO>
        try {
            Page<CodigoDescuento> codigosPage = codigoDescuentoRepository.findAll(pageable);

            if (!codigosPage.hasContent()) {
                throw new ResourceNotFoundException("códigos de descuento");
            }
            // Mapeo CRÍTICO: Transforma Page<Entidad> a Page<DTO>
            return codigosPage.map(this::mapToDto);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al acceder a los datos: " + ex.getMostSpecificCause().getMessage());
        }
    }

    @Transactional(readOnly = true)
    @Override
    public CodigoDescuentoDto findById(Integer id) { // <-- CORREGIDO: Retorna DTO
        CodigoDescuento codigo = findEntityById(id);
        return mapToDto(codigo);
    }

    @Transactional(readOnly = true)
    @Override
    public CodigoDescuentoDto findByCodigo(String codigo) { // <-- CORREGIDO: Retorna DTO
        try {
            CodigoDescuento codigoDescuento = codigoDescuentoRepository.findByCodigo(codigo)
                    .orElseThrow(() -> new ResourceNotFoundException("código de descuento", "codigo", codigo));
            return mapToDto(codigoDescuento);
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al buscar el código de descuento: " + ex.getMostSpecificCause().getMessage());
        }
    }

    @Transactional(readOnly = true)
    @Override
    public CodigoDescuento findEntityById(Integer id) { // Método de soporte para el borrado
        try {
            return codigoDescuentoRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("código de descuento", "id", id));
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al buscar el código de descuento: " + ex.getMostSpecificCause().getMessage());
        }
    }


    // ====================================================================
    // MÉTODOS DE ESCRITURA (Devuelven DTOs)
    // ====================================================================

    @Transactional
    @Override
    public CodigoDescuentoDto save(CodigoDescuentoDto codigoDescuentoDto) { // <-- CORREGIDO: Retorna DTO
        try {
            CodigoDescuento codigoDescuento = CodigoDescuento.builder()
                    .id(codigoDescuentoDto.getId())
                    .codigo(codigoDescuentoDto.getCodigo())
                    .porcentajeDescuento(codigoDescuentoDto.getPorcentajeDescuento())
                    .fechaExpiracion(codigoDescuentoDto.getFechaExpiracion())
                    .build();

            CodigoDescuento codigoGuardado = codigoDescuentoRepository.save(codigoDescuento);
            return mapToDto(codigoGuardado); // Mapeamos y devolvemos el DTO

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al guardar el código de descuento: " + ex.getMostSpecificCause().getMessage());
        }
    }

    // ====================================================================
    // MÉTODOS DE CONTROL (Delete, Exists)
    // ====================================================================

    @Transactional
    @Override
    public void delete(CodigoDescuento codigoDescuento) {
        try {
            if (!codigoDescuentoRepository.existsById(codigoDescuento.getId())) {
                throw new ResourceNotFoundException("código de descuento", "id", codigoDescuento.getId());
            }
            codigoDescuentoRepository.delete(codigoDescuento);
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al eliminar el código de descuento: " + ex.getMostSpecificCause().getMessage());
        }
    }

    @Transactional(readOnly = true)
    @Override
    public boolean existsById(Integer id) {
        try {
            return codigoDescuentoRepository.existsById(id);
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al verificar existencia: " + ex.getMostSpecificCause().getMessage());
        }
    }
}