package com.amatista.tienda.dto;

import com.amatista.tienda.model.Product;

import java.util.List;

public record ProductResponse(
        String id, String category, String name, String description,
        long priceUnit, Long priceWholesale,
        List<String> colors, List<String> shapes, List<String> sizes,
        String imageUrl) {

    public static ProductResponse from(Product p) {
        return new ProductResponse(p.getId(), p.getCategory(), p.getName(),
                p.getDescription(), p.getPriceUnit(), p.getPriceWholesale(),
                p.getColors(), p.getShapes(), p.getSizes(), p.getImageUrl());
    }
}