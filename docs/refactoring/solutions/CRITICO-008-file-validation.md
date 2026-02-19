# 🔴 CRÍTICO #008: Validación Estricta de Archivos

## Problema
```java
// Solo verifica que empiece con "image/" pero no valida extensión real
String extension = originalFilename.substring(originalFilename.lastIndexOf("."));
// Permite: malware.exe.jpg, evil.php.png
```

## Solución

### FileStorageServiceImpl.java Refactorizado
```java
@Service
public class FileStorageServiceImpl implements IFileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageServiceImpl.class);

    // Lista blanca de extensiones permitidas
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");
    
    // Lista blanca de content types permitidos
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
        "image/jpeg", "image/png", "image/gif", "image/webp"
    );
    
    // Tamaño máximo de archivo (5MB)
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    @Value("${upload.path}")
    private String uploadPath;

    @Value("${upload.base-url}")
    private String baseUrl;

    @Override
    public String save(MultipartFile file) {
        // 1. Validar que no esté vacío
        if (file.isEmpty()) {
            throw new BadRequestException("El archivo está vacío.");
        }

        // 2. Validar tamaño
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BadRequestException("El archivo excede el tamaño máximo de 5MB.");
        }

        // 3. Validar content type
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Tipo de archivo no permitido. Solo se aceptan: JPG, PNG, GIF, WebP");
        }

        // 4. Validar extensión del nombre original
        String originalFilename = StringUtils.cleanPath(
            Objects.requireNonNull(file.getOriginalFilename())
        );
        
        // Prevenir path traversal
        if (originalFilename.contains("..")) {
            throw new BadRequestException("Nombre de archivo inválido.");
        }

        String extension = getExtension(originalFilename).toLowerCase();
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BadRequestException("Extensión de archivo no permitida. Solo se aceptan: " + ALLOWED_EXTENSIONS);
        }

        // 5. Validar magic bytes (firma del archivo)
        if (!isValidImageMagicBytes(file)) {
            throw new BadRequestException("El contenido del archivo no corresponde a una imagen válida.");
        }

        try {
            // 6. Crear directorio si no existe
            Path uploadDir = Paths.get(uploadPath);
            if (!Files.exists(uploadDir)) {
                Files.createDirectories(uploadDir);
            }

            // 7. Generar nombre seguro
            String safeFilename = UUID.randomUUID().toString() + extension;
            Path filePath = uploadDir.resolve(safeFilename);

            // 8. Guardar archivo
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            log.info("Archivo guardado: {} (original: {})", safeFilename, originalFilename);
            return baseUrl + safeFilename;

        } catch (IOException ex) {
            log.error("Error al guardar archivo: {}", ex.getMessage());
            throw new BadRequestException("Error al guardar el archivo.");
        }
    }

    private String getExtension(String filename) {
        int lastDot = filename.lastIndexOf('.');
        if (lastDot == -1) {
            return "";
        }
        return filename.substring(lastDot);
    }

    private boolean isValidImageMagicBytes(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            if (bytes.length < 4) return false;

            // JPEG: FF D8 FF
            if (bytes[0] == (byte) 0xFF && bytes[1] == (byte) 0xD8 && bytes[2] == (byte) 0xFF) {
                return true;
            }

            // PNG: 89 50 4E 47
            if (bytes[0] == (byte) 0x89 && bytes[1] == (byte) 0x50 && 
                bytes[2] == (byte) 0x4E && bytes[3] == (byte) 0x47) {
                return true;
            }

            // GIF: 47 49 46 38
            if (bytes[0] == (byte) 0x47 && bytes[1] == (byte) 0x49 && 
                bytes[2] == (byte) 0x46 && bytes[3] == (byte) 0x38) {
                return true;
            }

            // WebP: 52 49 46 46 ... 57 45 42 50
            if (bytes.length > 12 && bytes[0] == (byte) 0x52 && bytes[1] == (byte) 0x49 &&
                bytes[2] == (byte) 0x46 && bytes[3] == (byte) 0x46 &&
                bytes[8] == (byte) 0x57 && bytes[9] == (byte) 0x45 &&
                bytes[10] == (byte) 0x42 && bytes[11] == (byte) 0x50) {
                return true;
            }

            return false;
        } catch (IOException e) {
            return false;
        }
    }

    // ... método delete existente con logging mejorado
}
```

## Test de Validación
```java
@Test
void save_DeberiaRechazar_ArchivoConExtensionFalsa() {
    // Crear archivo .exe disfrazado de .jpg
    MockMultipartFile fakeImage = new MockMultipartFile(
        "file", "malware.exe.jpg", "image/jpeg",
        new byte[]{0x4D, 0x5A} // Magic bytes de EXE
    );

    assertThrows(BadRequestException.class, () -> {
        fileStorageService.save(fakeImage);
    });
}
```

## Estimación: 3 horas

