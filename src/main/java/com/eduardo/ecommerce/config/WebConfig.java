package com.eduardo.ecommerce.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configuración web para recursos estáticos y versionamiento de API
 *
 * CRÍTICO-003 FIX: Eliminada configuración CORS duplicada
 * MEDIO-013 FIX: Agregado interceptor de versionamiento de API
 *
 * Responsabilidades:
 * - Mapear archivos estáticos (/uploads/**)
 * - CORS ahora gestionado centralmente en CorsConfig
 * - Versionamiento y deprecación de APIs
 *
 * @author Sistema de Configuración
 * @since CRÍTICO-003 fix, MEDIO-013 fix
 */
@Slf4j
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${upload.path:uploads/}")
    private String uploadPath;

    @Value("${upload.base-url:http://localhost:8090/uploads/}")
    private String uploadBaseUrl;

    // ✅ MEDIO-013 FIX: Inyección del interceptor de versionamiento
    private final ApiVersionInterceptor apiVersionInterceptor;

    public WebConfig(ApiVersionInterceptor apiVersionInterceptor) {
        this.apiVersionInterceptor = apiVersionInterceptor;
    }

    // ✅ MEDIO-013 FIX: Registrar interceptor para manejo de versiones
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        log.info("🔧 Configurando interceptors de API...");
        registry.addInterceptor(apiVersionInterceptor)
                .addPathPatterns("/api/**");
        log.info("✅ ApiVersionInterceptor registrado para /api/**");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        log.info("📁 Configurando mapeo de archivos estáticos:");
        log.info("   📂 Ruta física: {}", uploadPath);
        log.info("   🌐 URL pública: /uploads/**");

        // Mapea la URL pública /uploads/** a la carpeta física configurada
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:./" + uploadPath);

        log.info("✅ Recursos estáticos configurados correctamente");
    }
}
