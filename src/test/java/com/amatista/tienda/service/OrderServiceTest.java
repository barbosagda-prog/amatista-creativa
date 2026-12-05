package com.amatista.tienda.service;

import com.amatista.tienda.dto.OrderRequest;
import com.amatista.tienda.model.Order;
import com.amatista.tienda.model.Product;
import com.amatista.tienda.repository.OrderRepository;
import com.amatista.tienda.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock ProductRepository productRepository;
    @Mock OrderRepository orderRepository;
    @InjectMocks OrderService service;

    Product camisa;
    Product gorraSinOpciones;

    @BeforeEach
    void setUp() {
        camisa = Product.builder().id("p1").name("Camisa").priceUnit(50_000)
                .colors(List.of("Rojo", "Azul")).sizes(List.of("S", "M")).active(true).build();
        gorraSinOpciones = Product.builder().id("p2").name("Gorra").priceUnit(20_000)
                .active(true).build();
    }

    private OrderRequest request(List<OrderRequest.Item> items) {
        return new OrderRequest("  Ana Pérez ", " 3001234567 ", " ana@correo.com ",
                " Bogotá ", " Calle 1 # 2-3 ", "sin notas", items);
    }

    @Test
    void pedidoValido_calculaTotal_estadoPendiente_y_recortaEspacios() {
        when(productRepository.findAllById(any())).thenReturn(List.of(camisa, gorraSinOpciones));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        Order order = service.create(request(List.of(
                new OrderRequest.Item("p1", "Rojo", "M", 2),
                new OrderRequest.Item("p2", null, null, 1))));

        assertThat(order.getTotal()).isEqualTo(2 * 50_000 + 20_000);
        assertThat(order.getStatus()).isEqualTo("PENDIENTE");
        assertThat(order.getCustomerName()).isEqualTo("Ana Pérez");
        assertThat(order.getItems()).hasSize(2);
        assertThat(order.getItems().get(0).getColor()).isEqualTo("Rojo");
        assertThat(order.getItems().get(1).getColor()).isNull();
        assertThat(order.getCreatedAt()).isNotNull();
    }

    @Test
    void productoInexistente_lanza400_y_noGuarda() {
        when(productRepository.findAllById(any())).thenReturn(List.of());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.create(request(List.of(new OrderRequest.Item("x", null, null, 1)))));

        assertThat(ex.getStatusCode().value()).isEqualTo(400);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void productoInactivo_lanza400() {
        camisa.setActive(false);
        when(productRepository.findAllById(any())).thenReturn(List.of(camisa));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.create(request(List.of(new OrderRequest.Item("p1", "Rojo", "M", 1)))));

        assertThat(ex.getStatusCode().value()).isEqualTo(400);
    }

    @Test
    void colorNoPermitido_lanza400() {
        when(productRepository.findAllById(any())).thenReturn(List.of(camisa));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.create(request(List.of(new OrderRequest.Item("p1", "Verde", "M", 1)))));

        assertThat(ex.getStatusCode().value()).isEqualTo(400);
        assertThat(ex.getReason()).contains("color");
    }

    @Test
    void tallaFaltante_lanza400() {
        when(productRepository.findAllById(any())).thenReturn(List.of(camisa));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.create(request(List.of(new OrderRequest.Item("p1", "Rojo", null, 1)))));

        assertThat(ex.getReason()).contains("talla");
    }
}
