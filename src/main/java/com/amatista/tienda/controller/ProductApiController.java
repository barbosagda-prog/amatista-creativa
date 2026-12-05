package com.amatista.tienda.controller;

import com.amatista.tienda.dto.ProductResponse;
import com.amatista.tienda.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductApiController {

    private final ProductService productService;

    @GetMapping
    public List<ProductResponse> list() {
        return productService.listActive().stream().map(ProductResponse::from).toList();
    }
}