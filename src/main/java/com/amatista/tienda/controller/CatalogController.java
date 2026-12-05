package com.amatista.tienda.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Sirve la página del catálogo. Los productos ya no se pintan aquí:
 * el navegador los pide con GET /api/products (ProductApiController)
 * y los dibuja con static/js/app.js.
 */
@Controller
public class CatalogController {

    @Value("${app.store.whatsapp}")
    private String whatsapp;

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("whatsapp", whatsapp);
        return "catalog";
    }
}
