package com.eduardo.ecommerce.service.impl;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.exception.ResourceNotFoundException;
import com.eduardo.ecommerce.repository.ReseniaRepository;
import com.eduardo.ecommerce.repository.ClienteRepository;
import com.eduardo.ecommerce.repository.ProductoRepository;
import com.eduardo.ecommerce.repository.DetallePedidoRepository;
import com.eduardo.ecommerce.model.dto.ReseniaDto;
import com.eduardo.ecommerce.model.dto.ReseniaResponseDto;
import com.eduardo.ecommerce.model.entity.Cliente;
import com.eduardo.ecommerce.model.entity.Producto;
import com.eduardo.ecommerce.model.entity.Resenia;
import com.eduardo.ecommerce.service.IReseniaService;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReseniaServiceImpl implements IReseniaService {

    private final ReseniaRepository reseniaRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final DetallePedidoRepository detallePedidoRepository;

    public ReseniaServiceImpl(ReseniaRepository reseniaRepository, ClienteRepository clienteRepository,
                              ProductoRepository productoRepository, DetallePedidoRepository detallePedidoRepository) {
        this.reseniaRepository = reseniaRepository;
        this.clienteRepository = clienteRepository;
        this.productoRepository = productoRepository;
        this.detallePedidoRepository = detallePedidoRepository;
    }

    // LISTADO: Devuelve Page<ReseniaResponseDto>
    @Transactional(readOnly = true)
    @Override
    public Page<ReseniaResponseDto> listByProductoId(Integer productoId, Pageable pageable) {
        try {
            Page<Resenia> reseniasPage = reseniaRepository.findByProductoId(productoId, pageable);

            if (!reseniasPage.hasContent()) {
                throw new ResourceNotFoundException("reseñas");
            }

            return reseniasPage.map(this::mapToReseniaResponseDto);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al acceder a los datos: " + ex.getMostSpecificCause().getMessage());
        }
    }

    // SAVE: Devuelve ReseniaDto
    @Transactional
    @Override
    public ReseniaDto save(ReseniaDto reseniaDto, Integer clienteId) {
        try {
            Cliente cliente = clienteRepository.findById(clienteId)
                    .orElseThrow(() -> new ResourceNotFoundException("cliente", "id", clienteId));

            Producto producto = productoRepository.findById(reseniaDto.getProductoId())
                    .orElseThrow(() -> new ResourceNotFoundException("producto", "id", reseniaDto.getProductoId()));

            if (!clienteHaCompradoProducto(clienteId, reseniaDto.getProductoId())) {
                throw new BadRequestException("Solo puedes dejar una reseña para productos que has comprado.");
            }
            if (existeReseniaDeCliente(clienteId, reseniaDto.getProductoId())) {
                throw new BadRequestException("Ya has dejado una reseña para este producto");
            }

            Resenia reseniaGuardada = reseniaRepository.save(Resenia.builder()
                    .comentario(reseniaDto.getComentario())
                    .calificacion(reseniaDto.getCalificacion())
                    .cliente(cliente)
                    .producto(producto)
                    .build());

            return ReseniaDto.builder()
                    .id(reseniaGuardada.getId())
                    .comentario(reseniaGuardada.getComentario())
                    .calificacion(reseniaGuardada.getCalificacion())
                    .productoId(reseniaGuardada.getProducto().getId())
                    .clienteId(reseniaGuardada.getCliente().getId())
                    .build();

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al guardar la reseña: " + ex.getMostSpecificCause().getMessage());
        }
    }

    // FIND BY ID (API): Devuelve DTO
    @Transactional(readOnly = true)
    @Override
    public ReseniaDto findById(Integer id) {
        Resenia resenia = findEntityById(id);
        return ReseniaDto.builder()
                .id(resenia.getId())
                .comentario(resenia.getComentario())
                .calificacion(resenia.getCalificacion())
                .fecha(resenia.getFecha())
                .clienteId(resenia.getCliente().getId())
                .clienteNombre(resenia.getCliente().getNombre() + " " + resenia.getCliente().getApellido())
                .productoId(resenia.getProducto().getId())
                .build();
    }

    // FIND ENTITY BY ID (SOPORTE): Devuelve Entidad para uso interno (DELETE)
    @Transactional(readOnly = true)
    @Override
    public Resenia findEntityById(Integer id) {
        try {
            return reseniaRepository.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("reseña", "id", id));
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al buscar la reseña: " + ex.getMostSpecificCause().getMessage());
        }
    }

    @Transactional
    @Override
    public void delete(Resenia resenia) {
        try {
            if (!reseniaRepository.existsById(resenia.getId())) {
                throw new ResourceNotFoundException("reseña", "id", resenia.getId());
            }
            reseniaRepository.delete(resenia);
        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al eliminar la reseña: " + ex.getMostSpecificCause().getMessage());
        }
    }

    @Transactional(readOnly = true)
    @Override
    public boolean existeReseniaDeCliente(Integer clienteId, Integer productoId) {
        return reseniaRepository.existsByClienteIdAndProductoId(clienteId, productoId);
    }

    @Transactional(readOnly = true)
    @Override
    public boolean clienteHaCompradoProducto(Integer clienteId, Integer productoId) {
        return detallePedidoRepository.existsByPedido_ClienteIdAndProducto_Id(clienteId, productoId);
    }

    // MÉTODO AUXILIAR PARA MAPEO
    private ReseniaResponseDto mapToReseniaResponseDto(Resenia resenia) {
        return ReseniaResponseDto.builder()
                .id(resenia.getId())
                .comentario(resenia.getComentario())
                .calificacion(resenia.getCalificacion())
                .fecha(resenia.getFecha())
                .clienteId(resenia.getCliente().getId())
                .clienteNombre(resenia.getCliente().getNombre() + " " + resenia.getCliente().getApellido())
                .productoId(resenia.getProducto().getId())
                .productoNombre(resenia.getProducto().getNombre())
                .build();
    }
}