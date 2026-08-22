package com.urban.kicks.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.nio.file.Paths;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        try {
            Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads");
            String uploadPath = uploadDir.toUri().toString();
            registry.addResourceHandler("/uploads/**")
                    .addResourceLocations(uploadPath)
                    .setCachePeriod(3600);
        } catch (Exception e) {
            System.out.println("WebConfig: no se pudo registrar recursos /uploads: " + e.getMessage());
        }
    }
}

