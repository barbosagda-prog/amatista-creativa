package com.amatista.tienda.controller;

import com.amatista.tienda.config.SecurityConfig;
import com.amatista.tienda.model.Order;
import com.amatista.tienda.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** POST /api/orders: 201 con pedido válido y 400 con datos inválidos. Sin token CSRF (el /api lo ignora). */
@WebMvcTest(OrderController.class)
@Import(SecurityConfig.class)
class OrderControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean OrderService orderService;

    private static final String VALIDO = """
            {"name":"Ana Pérez","phone":"3001234567","email":"ana@correo.com",
             "city":"Bogotá","address":"Calle 1 # 2-3","notes":"",
             "items":[{"productId":"p1","color":"Rojo","size":"M","quantity":2}]}""";

    @Test
    void pedidoValido_devuelve201_conIdCodigoYTotal() throws Exception {
        Order creado = Order.builder().id("665f1c2e9a1b2c3d4e5f6a7b").total(100_000).build();
        when(orderService.create(any())).thenReturn(creado);

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("665f1c2e9a1b2c3d4e5f6a7b"))
                .andExpect(jsonPath("$.code").value("5F6A7B"))
                .andExpect(jsonPath("$.total").value(100000));
    }

    @Test
    void cuerpoVacio_devuelve400() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void correoInvalido_devuelve400() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO.replace("ana@correo.com", "no-es-correo")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void telefonoInvalido_devuelve400() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO.replace("3001234567", "abc")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cantidadFueraDeRango_devuelve400() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO.replace("\"quantity\":2", "\"quantity\":0")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void carritoVacio_devuelve400() throws Exception {
        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON)
                        .content(VALIDO.replaceAll("\"items\":\\[.*\\]\\}", "\"items\":[]}")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void productoNoDisponible_elServicioLanza400() throws Exception {
        when(orderService.create(any()))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Producto no disponible"));

        mvc.perform(post("/api/orders").contentType(MediaType.APPLICATION_JSON).content(VALIDO))
                .andExpect(status().isBadRequest());
    }
}
