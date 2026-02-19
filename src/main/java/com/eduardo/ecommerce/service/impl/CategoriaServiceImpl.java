package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.model.dto.CategoriaDto;
import com.eduardo.ecommerce.model.dto.CategoriaOptionDto;
import com.eduardo.ecommerce.model.entity.Categoria;
import com.eduardo.ecommerce.repository.CategoriaRepository;
import com.eduardo.ecommerce.service.ICategoriaService;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true) // ✅ Por defecto, todos los métodos son de solo lectura
public class CategoriaServiceImpl implements ICategoriaService {

    private final CategoriaRepository categoriaRepository;

    public CategoriaServiceImpl(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    // ====================================================================
    // MÉTODOS DE LECTURA
    // ====================================================================

    @Override
    @Transactional(readOnly = true)
    public List<CategoriaDto> listAll() {
        return categoriaRepository.findAll().stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    // ✅ ALTO-008 FIX: Lista con límite para evitar OutOfMemory
    @Override
    @Transactional(readOnly = true)
    public List<CategoriaDto> listAll(int limit) {
        // Usar paginación para limitar resultados y evitar problemas de memoria
        Pageable pageable = org.springframework.data.domain.PageRequest.of(0, Math.min(limit, 1000)); // Máximo 1000
        Page<CategoriaDto> page = categoriaRepository.findAllWithProductCount(pageable);
        return page.getContent();
    }

    // ✅ ALTO-008 FIX: Opciones ligeras para selectores/dropdowns
    @Override
    @Transactional(readOnly = true)
    public List<CategoriaOptionDto> listOptions() {
        return categoriaRepository.findAllOptions();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CategoriaDto> listAll(Pageable pageable) {
        // Usa la consulta optimizada que ya devuelve el DTO con el conteo de productos
        return categoriaRepository.findAllWithProductCount(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public CategoriaDto findById(Integer id) {
        Categoria categoria = findEntityById(id);
        // Devuelve un DTO simple, el conteo solo es relevante en el listado
        return mapToDto(categoria);
    }

    @Override
    @Transactional(readOnly = true)
    public Categoria findEntityById(Integer id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("categoría", "id", id));
    }

    // ====================================================================
    // MÉTODOS DE PERSISTENCIA
    // ====================================================================

    @Override
    @Transactional
    public CategoriaDto save(CategoriaDto categoriaDto) {
        try {
            Categoria categoria;
            // Si es una actualización, cargamos la entidad existente
            if (categoriaDto.getId() != null) {
                categoria = findEntityById(categoriaDto.getId());
            } else {
                // Si es una creación, instanciamos una nueva
                categoria = new Categoria();
            }

            categoria.setNombre(categoriaDto.getNombre());
            categoria.setDescripcion(categoriaDto.getDescripcion()); // Manejo del nuevo campo

            Categoria categoriaGuardada = categoriaRepository.save(categoria);
            return mapToDto(categoriaGuardada);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al guardar la categoría: " + ex.getMostSpecificCause().getMessage());
        }
    }

    @Override
    @Transactional
    public void delete(Categoria categoria) {
        try {
            if (!existsById(categoria.getId())) {
                throw new ResourceNotFoundException("categoría", "id", categoria.getId());
            }
            // La base de datos (ON DELETE RESTRICT) lanzará una excepción si la categoría está en uso
            categoriaRepository.delete(categoria);
        } catch (DataIntegrityViolationException ex) {
            // Capturamos el error específico de la base de datos
            throw new BadRequestException("No se puede eliminar la categoría porque tiene productos asociados.");
        }
    }

    // ====================================================================
    // MÉTODOS DE CONTROL
    // ====================================================================

    @Override
    @Transactional(readOnly = true)
    public boolean existsById(Integer id) {
        return categoriaRepository.existsById(id);
    }

    // ====================================================================
    // MÉTODO PRIVADO DE MAPEO
    // ====================================================================

    private CategoriaDto mapToDto(Categoria categoria) {
        return CategoriaDto.builder()
                .id(categoria.getId())
                .nombre(categoria.getNombre())
                .descripcion(categoria.getDescripcion())
                .build();
    }
}