package com.urban.kicks.servicios.impl;

import com.urban.kicks.Modelos.Usuario;
import com.urban.kicks.repositorios.UsuarioRepository;
import com.urban.kicks.servicios.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

@Service
public class UserServiceImpl implements UserService {

    private final UsuarioRepository usuarioRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    @Autowired
    public UserServiceImpl(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    @Override
    public Usuario registrar(Usuario usuario) {
        String contrasena = usuario.getPassword();
        usuario.setPassword(passwordEncoder.encode(contrasena));
        usuario.setFechaCreacion(Instant.now());
        return usuarioRepository.save(usuario);
    }

    @Override
    public Usuario obtenerPorCorreo(String correo) {
        return null;
    }

    @Override
    public Optional<Usuario> buscarPorCorreo(String correo) {
        return usuarioRepository.findByCorreo(correo);
    }

}
