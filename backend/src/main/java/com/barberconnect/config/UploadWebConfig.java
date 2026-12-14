package com.barberconnect.config;

import com.barberconnect.service.ImagemService;
import java.time.Duration;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Serve somente as imagens geradas pelo sistema, a partir do diretório de uploads (fora do código). */
@Configuration
public class UploadWebConfig implements WebMvcConfigurer {

    private final ImagemService imagens;

    public UploadWebConfig(ImagemService imagens) {
        this.imagens = imagens;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String local = imagens.diretorio().toUri().toString();
        registry.addResourceHandler(ImagemService.PREFIXO_URL + "**")
                .addResourceLocations(local.endsWith("/") ? local : local + "/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic());
    }
}
