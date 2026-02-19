package com.eduardo.ecommerce.controller;

import com.eduardo.ecommerce.exception.BadRequestException;
import com.eduardo.ecommerce.model.dto.CodigoDescuentoDto;
import com.eduardo.ecommerce.model.entity.CodigoDescuento;
import com.eduardo.ecommerce.model.payload.MensajeResponse;
import com.eduardo.ecommerce.service.ICodigoDescuentoService;
import jakarta.validation.Valid;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Date;

@RestController
@RequestMapping("/api/v1/admin/descuentos")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class DescuentoController {

    private final ICodigoDescuentoService codigoDescuentoService;

    public DescuentoController(ICodigoDescuentoService codigoDescuentoService) {
        this.codigoDescuentoService = codigoDescuentoService;
    }

    // Obtener todos los códigos de descuento
    @GetMapping
    public ResponseEntity<MensajeResponse> showAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sortBy
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy).ascending());

        // CORREGIDO: Recibe Page<CodigoDescuentoDto>
        Page<CodigoDescuentoDto> codigosPage = codigoDescuentoService.listAll(pageable);

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Página de códigos de descuento obtenida correctamente")
                .data(codigosPage)
                .build();

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    // Obtener un código de descuento por ID
    @GetMapping("/{id}")
    public ResponseEntity<?> showById(@PathVariable Integer id) {
        // CORREGIDO: Llama a findById que devuelve DTO
        CodigoDescuentoDto responseDto = codigoDescuentoService.findById(id);

        MensajeResponse response = MensajeResponse.builder()
                .timestamp(new Date())
                .status(HttpStatus.OK.value())
                .success(true)
                .message("Código de descuento encontrado")
                .data(responseDto)
                .build();

        return new ResponseEntity<>(response, HttpStatus.OK);
    }

    // Crear un nuevo código de descuento
    @PostMapping
    public ResponseEntity<?> create(@RequestBody @Valid CodigoDescuentoDto codigoDescuentoDto) {
        try {
            // CORREGIDO: El servicio devuelve DTO
            CodigoDescuentoDto responseDto = codigoDescuentoService.save(codigoDescuentoDto);

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.CREATED.value())
                    .success(true)
                    .message("Código de descuento guardado correctamente")
                    .data(responseDto)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.CREATED);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al guardar el código de descuento: " + ex.getMessage());
        }
    }

    // Actualizar un código de descuento
    @PutMapping("/{id}")
    public ResponseEntity<?> update(@RequestBody @Valid CodigoDescuentoDto codigoDescuentoDto, @PathVariable Integer id) {
        try {
            if (!codigoDescuentoService.existsById(id)) {
                throw new BadRequestException("Código de descuento no encontrado con id: " + id);
            }

            codigoDescuentoDto.setId(id);
            // CORREGIDO: El servicio devuelve DTO
            CodigoDescuentoDto responseDto = codigoDescuentoService.save(codigoDescuentoDto);

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.OK.value())
                    .success(true)
                    .message("Código de descuento actualizado correctamente")
                    .data(responseDto)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.OK);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al actualizar el código de descuento: " + ex.getMessage());
        }
    }

    // Eliminar un código de descuento
    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Integer id) {
        try {
            // Usamos findEntityById para obtener la entidad para el borrado
            CodigoDescuento codigoDescuento = codigoDescuentoService.findEntityById(id);
            codigoDescuentoService.delete(codigoDescuento);

            MensajeResponse response = MensajeResponse.builder()
                    .timestamp(new Date())
                    .status(HttpStatus.OK.value())
                    .success(true)
                    .message("Código de descuento eliminado correctamente")
                    .data(null)
                    .build();

            return new ResponseEntity<>(response, HttpStatus.OK);

        } catch (DataAccessException ex) {
            throw new BadRequestException("Error al eliminar el código de descuento: " + ex.getMessage());
        }
    }
}