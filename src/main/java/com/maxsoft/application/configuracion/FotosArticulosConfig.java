package com.maxsoft.application.configuracion;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sirve las fotos de los artículos desde una carpeta de la PC servidor, en
 * /fotos/**. Así la URL de un artículo puede ser, por ejemplo,
 * http://192.168.1.10:8082/fotos/arroz.jpg sin montar otro servidor web.
 * La carpeta se cambia con colmadom.fotos.carpeta.
 */
@Configuration
public class FotosArticulosConfig implements WebMvcConfigurer {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(FotosArticulosConfig.class);

    private final Path carpeta;

    public FotosArticulosConfig(@Value("${colmadom.fotos.carpeta:C:/colmadom/fotos}") String carpeta) {
        this.carpeta = Path.of(carpeta).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.carpeta);
        } catch (IOException e) {
            log.warn("No se pudo crear la carpeta de fotos {}: {}", this.carpeta, e.getMessage());
        }
        log.info("Fotos de artículos: carpeta {} servida en /fotos/", this.carpeta);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/fotos/**")
                .addResourceLocations(carpeta.toUri().toString())
                .setCacheControl(CacheControl.maxAge(1, TimeUnit.HOURS));
    }
}
