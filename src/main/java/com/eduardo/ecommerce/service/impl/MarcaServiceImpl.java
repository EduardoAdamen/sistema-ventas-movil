package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.MarcaDto;
import com.eduardo.ecommerce.model.entity.Marca;
import com.eduardo.ecommerce.repository.MarcaRepository;
import com.eduardo.ecommerce.service.IMarcaService;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MarcaServiceImpl implements IMarcaService {

    private final MarcaRepository marcaRepository;

    public MarcaServiceImpl(MarcaRepository marcaRepository) {
        this.marcaRepository = marcaRepository;
    }

    // ====================================================================
    // MÉTODOS DE LECTURA (READ)
    // ====================================================================

    @Transactional(readOnly = true)
    @Override
    public Page<MarcaDto> listAll(Pageable pageable) {
        try {
            Page<Marca> marcasPage = marcaRepository.findAll(pageable);

            if (!marcasPage.hasContent()) {
                throw new ResourceNotFoundException("marcas");
            }

            return marcasPage.map(this::mapToDto);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al acceder a los datos paginados: " + ex.getMostSpecificCause().getMessage());
        }
    }

    @Transactional(readOnly = true)
    @Override
    public MarcaDto findById(Integer id) {
        Marca marca = findEntityById(id);
        return mapToDto(marca);
    }

    @Transactional(readOnly = true)
    @Override
    public Marca findEntityById(Integer id) {
        try {
            return marcaRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("marca", "id", id));
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al buscar la marca: " + ex.getMostSpecificCause().getMessage());
        }
    }

    // ====================================================================
    // MÉTODOS DE PERSISTENCIA (CREATE / UPDATE / DELETE)
    // ====================================================================

    @Transactional
    @Override
    public MarcaDto save(MarcaDto marcaDto) { // Usado para CREACIÓN (POST)
        try {
            if (marcaDto.getId() != null && existsById(marcaDto.getId())) {
                throw new BadRequestException("Use PUT para actualizar, este ID ya existe.");
            }

            Marca marca = Marca.builder()
                    .nombre(marcaDto.getNombre())
                    .descripcion(marcaDto.getDescripcion())
                    .build();

            Marca marcaGuardada = marcaRepository.save(marca);
            return mapToDto(marcaGuardada);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al crear la marca: " + ex.getMostSpecificCause().getMessage());
        }
    }

    @Transactional
    @Override
    public MarcaDto update(Integer id, MarcaDto marcaDto) { // NUEVO: Usado para EDICIÓN (PUT)
        try {
            Marca marca = findEntityById(id); // Verifica si existe y lanza 404 si no

            marca.setNombre(marcaDto.getNombre());
            marca.setDescripcion(marcaDto.getDescripcion());

            Marca marcaGuardada = marcaRepository.save(marca);
            return mapToDto(marcaGuardada);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al actualizar la marca: " + ex.getMostSpecificCause().getMessage());
        }
    }

    @Transactional
    @Override
    public void delete(Integer id) {
        try {
            Marca marcaToDelete = findEntityById(id); // Verifica si existe

            // NOTA: La base de datos se encargará de poner marca_id = NULL en los productos asociados.
            marcaRepository.delete(marcaToDelete);
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al eliminar la marca: " + ex.getMostSpecificCause().getMessage());
        }
    }

    @Transactional(readOnly = true)
    @Override
    public boolean existsById(Integer id) {
        try {
            return marcaRepository.existsById(id);
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al verificar existencia: " + ex.getMostSpecificCause().getMessage());
        }
    }

    // ====================================================================
    // MÉTODOS PRIVADOS DE MAPEO
    // ====================================================================

    private MarcaDto mapToDto(Marca marca) {
        return MarcaDto.builder()
                .id(marca.getId())
                .nombre(marca.getNombre())
                .descripcion(marca.getDescripcion())
                .build();
    }
}