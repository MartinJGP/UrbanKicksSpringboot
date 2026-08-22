package com.urban.kicks.controller;

import com.urban.kicks.Modelos.Pedido;
import com.urban.kicks.Modelos.Usuario;
import com.urban.kicks.repositorios.UsuarioRepository;
import com.urban.kicks.repositorios.PedidoRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;


@Controller
public class CuentaController {

    private final UsuarioRepository usuarioRepository;
    private final PedidoRepository pedidoRepository;

    public CuentaController(UsuarioRepository usuarioRepository, PedidoRepository pedidoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.pedidoRepository = pedidoRepository;
    }

    @GetMapping("/miperfil")
    public String miCuenta(Authentication authentication,Model model) {
        if (authentication.getName() == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        String name = authentication.getName();
        Optional<Usuario> u = usuarioRepository.findByCorreo(name);
        if (u.isPresent()) {
            model.addAttribute("usuario", u.get());
        } else {
            usuarioRepository.findByUsuario(name).ifPresent(user -> model.addAttribute("usuario", user));
        }

        if (model.containsAttribute("usuario")) {
            Object obj = model.getAttribute("usuario");
            if (obj instanceof Usuario) {
                Usuario uu = (Usuario) obj;
                try {
                    List<Pedido> pedidos = pedidoRepository.findByIdUsuario_Id(uu.getId());
                    model.addAttribute("pedidos", pedidos);

                    List<Pedido> pedidosFiltrados = new ArrayList<>();
                    if (pedidos != null) {
                        for (Pedido p : pedidos) {
                            if (p == null) continue;
                            String est = p.getEstado();
                            if (est == null || !"CARRITO".equalsIgnoreCase(est)) {
                                pedidosFiltrados.add(p);
                            }
                        }
                    }
                    model.addAttribute("pedidosFiltrados", pedidosFiltrados);
                } catch (Exception ex) {
                    model.addAttribute("pedidos", Collections.emptyList());
                    model.addAttribute("pedidosFiltrados", Collections.emptyList());
                }
            }
        }
        return "miperfil";
    }

    @GetMapping("/miperfil/editar")
    public String editarCuenta(Authentication authentication, Model model) {
        if (authentication == null || authentication.getName() == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        String name = authentication.getName();
        Optional<Usuario> u = usuarioRepository.findByCorreo(name);
        if (u.isPresent()) {
            model.addAttribute("usuario", u.get());
        } else {
            usuarioRepository.findByUsuario(name).ifPresent(user -> model.addAttribute("usuario", user));
        }
        return "editarPerfil";
    }

    @PostMapping("/miperfil/guardar")
    public String guardarCuenta(Authentication authentication,
                                @RequestParam(required = false) String nombre,
                                @RequestParam(required = false) String apellido,
                                @RequestParam(required = false) String dni,
                                @RequestParam(required = false) String celular) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return "redirect:/login";
        }
        String name = authentication.getName();
        Optional<Usuario> opt = usuarioRepository.findByCorreo(name);
        if (opt.isPresent()) {
            Usuario user = opt.get();
            user.setNombre(nombre);
            user.setApellido(apellido);
            user.setDni(dni);
            user.setCelular(celular);
            usuarioRepository.save(user);
        } else {
            Optional<Usuario> opt2 = usuarioRepository.findByUsuario(name);
            if (opt2.isPresent()) {
                Usuario user = opt2.get();
                user.setNombre(nombre);
                user.setApellido(apellido);
                user.setDni(dni);
                user.setCelular(celular);
                usuarioRepository.save(user);
            }
        }
        return "redirect:/miperfil";
    }
}
