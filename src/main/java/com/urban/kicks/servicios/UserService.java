package com.urban.kicks.servicios;

import com.urban.kicks.Modelos.Usuario;

import java.util.Optional;

public interface UserService {
    Usuario registrar(Usuario usuario);
    Usuario obtenerPorCorreo(String correo);
    Optional<Usuario> buscarPorCorreo(String correo);

}
