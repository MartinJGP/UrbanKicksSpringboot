package com.urban.kicks.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class PageController {

    @GetMapping("/about")
    public String sobreNosotros(){
        return "sobre-nosotros";
    }

    @GetMapping("/contacto")
    public String contacto(){
        return "contacto";
    }
}

