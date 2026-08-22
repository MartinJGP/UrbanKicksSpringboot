package com.urban.kicks.security;

import com.urban.kicks.Modelos.Usuario;
import com.urban.kicks.repositorios.UsuarioRepository;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.security.crypto.password.PasswordEncoder;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Configuration
public class DataInitializer {

    private static final Logger logger = LoggerFactory.getLogger(DataInitializer.class);

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final DataSource dataSource;

    public DataInitializer(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, DataSource dataSource) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.dataSource = dataSource;
    }

    @Transactional
    @EventListener(ApplicationReadyEvent.class)
    public void inicializar() {
        final String adminCorreo = "admin@admin.com";

        if (usuarioRepository.findByCorreo(adminCorreo).isEmpty()) {
            Usuario admin = new Usuario();
            admin.setUsuario("admin");
            admin.setCorreo(adminCorreo);
            // contraseña por defecto: "admin"
            admin.setPassword(passwordEncoder.encode("admin"));
            admin.setRol("ADMIN");
            admin.setEstado("ACTIVO");
            usuarioRepository.save(admin);
            logger.info("Usuario ADMIN creado con correo {}", adminCorreo);
        } else {
            logger.info("Usuario ADMIN ya existe, no se creó");
        }
    }
}
