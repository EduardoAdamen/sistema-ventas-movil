package com.eduardo.ecommerce.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * Servicio de almacenamiento de archivos
 *
 * CRÍTICO-008 FIX: Validación estricta implementada
 *
 * @since CRÍTICO-008 fix
 */
public interface IFileStorageService {

    /**
     * Guarda un archivo con validaciones estrictas de seguridad
     *
     * CRÍTICO-008 FIX: Validaciones implementadas:
     * - Tamaño de archivo (min/max)
     * - Tipo MIME permitido
     * - Extensión permitida
     * - Magic bytes (firma real del archivo)
     * - Prevención de path traversal
     * - Sanitización de nombre
     *
     * @param file El archivo a guardar
     * @return La URL pública del archivo guardado
     * @throws com.eduardo.ecommerce.exception.BadRequestException si el archivo no pasa las validaciones
     */
    String save(MultipartFile file);

    /**
     * Elimina un archivo del sistema de almacenamiento
     *
     * CRÍTICO-008 FIX: Validaciones de seguridad:
     * - Verificación de que la URL pertenece al servidor
     * - Prevención de path traversal en eliminación
     * - Sanitización del nombre del archivo
     *
     * @param fileUrl La URL del archivo a eliminar
     */
    void delete(String fileUrl);
}