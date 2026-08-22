package com.urban.kicks.controller;


import com.urban.kicks.Modelos.Usuario;
import com.urban.kicks.servicios.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;

@Controller
public class LoginController {

    private final UserService userService;

    @Autowired
    public LoginController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @PostMapping("/login")
    public String loginPost() {
        return "redirect:/home";
    }

    @GetMapping({"/", "/home"})
    public String home(Authentication authentication, Model model) {
        String username = "No cargado";
        if (authentication != null && authentication.getName() != null) {
            username = authentication.getName();

            Usuario usuario = userService.buscarPorCorreo(username).orElse(null);
            if (usuario != null) {
                username = usuario.getUsuario() != null ? usuario.getUsuario() : username;
                String rol = usuario.getRol();
                if (rol != null && "ADMIN".equalsIgnoreCase(rol.trim())) {

                    return "redirect:/admin/dashboard";
                }
            }
        }
        model.addAttribute("username", username);
        return "home";
    }

    @GetMapping("/registro")
    public String registroForm() {
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@RequestParam("correo") String correo,
                            @RequestParam("contrasena") String contrasena,
                            @RequestParam(value = "nombre", required = false) String nombre,
                            @RequestParam(value = "apellido", required = false) String apellido,
                            @RequestParam(value = "username", required = false) String username,
                            @RequestParam(value = "dni", required = false) String dni,
                            @RequestParam(value = "celular", required = false) String celular){

        if (userService.buscarPorCorreo(correo).isPresent()) {
            return "redirect:/registro?error=correo_existe";
        }
        Usuario usuario = new Usuario();
        usuario.setCorreo(correo);
        usuario.setUsuario(username);
        usuario.setPassword(contrasena);
        usuario.setNombre(nombre);
        usuario.setApellido(apellido);
        usuario.setDni(dni);
        usuario.setCelular(celular);
        usuario.setRol("CLIENTE");
        usuario.setEstado("ACTIVO");

        userService.registrar(usuario);

        return "redirect:/login?registrado";
    }
}
