package com.urban.kicks.controller;

import com.urban.kicks.Modelos.Usuario;
import com.urban.kicks.repositorios.UsuarioRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.DefaultCsrfToken;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import java.util.UUID;

@ControllerAdvice
public class GlobalControllerAdvice {

    private final UsuarioRepository usuarioRepository;

    public GlobalControllerAdvice(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI();
    }

    @ModelAttribute("loggedUsername")
    public String loggedUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        String name = auth.getName();
        if (name == null || "anonymousUser".equalsIgnoreCase(name)) {
            return null;
        }
        Optional<Usuario> u = usuarioRepository.findByCorreo(name);
        return u.map(Usuario::getUsuario).orElse(name);
    }

    @ModelAttribute("_csrf")
    public CsrfToken csrfToken(HttpServletRequest request) {
        // Revisar atributos habituales
        Object attr = request.getAttribute(CsrfToken.class.getName());
        if (attr instanceof CsrfToken) {
            CsrfToken existing = (CsrfToken) attr;
            if (existing.getToken() != null && !existing.getToken().trim().isEmpty()) {
                return existing;
            }
        }
        Object alt = request.getAttribute("_csrf");
        if (alt instanceof CsrfToken) {
            CsrfToken existing = (CsrfToken) alt;
            if (existing.getToken() != null && !existing.getToken().trim().isEmpty()) {
                return existing;
            }
        }

        // Si no existe un token válido, intentar crear uno seguro (sin guiones)
        String token = UUID.randomUUID().toString().replace("-", "");
        if (token == null || token.trim().isEmpty()) {
            // No podemos construir un DefaultCsrfToken válido; devolver null para evitar romper la petición
            return null;
        }
        try {
            CsrfToken fallback = new DefaultCsrfToken("X-CSRF-TOKEN", "_csrf", token);
            request.setAttribute(CsrfToken.class.getName(), fallback);
            request.setAttribute("_csrf", fallback);
            return fallback;
        } catch (IllegalArgumentException ex) {
            // Si por alguna razón la construcción falla, devolvemos null en vez de lanzar
            return null;
        }
    }

}
