package com.amatista.tienda.controller;

import com.amatista.tienda.config.SecurityConfig;
import com.amatista.tienda.model.Product;
import com.amatista.tienda.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** GET /api/products es público y devuelve 200 con la lista de productos activos. */
@WebMvcTest(ProductApiController.class)
@Import(SecurityConfig.class)
class ProductApiControllerTest {

    @Autowired MockMvc mvc;
    @MockitoBean ProductService productService;

    @Test
    void listar_devuelve200_y_json_conLosCampos() throws Exception {
        Product p = Product.builder().id("p1").category("Camisas").name("Camisa")
                .priceUnit(50_000).colors(List.of("Rojo")).sizes(List.of("M"))
                .imageUrl("/img/products/camisa.jpg").build();
        when(productService.listActive()).thenReturn(List.of(p));

        mvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value("p1"))
                .andExpect(jsonPath("$[0].priceUnit").value(50000))
                .andExpect(jsonPath("$[0].colors[0]").value("Rojo"));
    }

    @Test
    void listaVacia_devuelve200_y_arregloVacio() throws Exception {
        when(productService.listActive()).thenReturn(List.of());

        mvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
