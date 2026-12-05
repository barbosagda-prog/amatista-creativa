package com.amatista.tienda.service;

import com.amatista.tienda.dto.ProductForm;
import com.amatista.tienda.model.Product;
import com.amatista.tienda.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminProductServiceTest {

    @Mock ProductRepository repository;
    @Mock ImageStorageService images;
    @InjectMocks AdminProductService service;

    private ProductForm form() {
        ProductForm f = new ProductForm();
        f.setCategory(" Camisas ");
        f.setName(" Camisa básica ");
        f.setPriceUnit(45_000L);
        f.setColors("Rojo, Azul, Rojo");   // duplicado a propósito
        f.setSizes("S, M");
        f.setActive(true);
        return f;
    }

    @Test
    void create_asignaSiguientePosicion_recortaTextos_y_quitaDuplicados() throws IOException {
        when(repository.findFirstByOrderByPositionDesc())
                .thenReturn(Optional.of(Product.builder().position(7).build()));
        when(images.save(any())).thenReturn(null);
        when(repository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));

        Product p = service.create(form());

        assertThat(p.getPosition()).isEqualTo(8);
        assertThat(p.getCategory()).isEqualTo("Camisas");
        assertThat(p.getName()).isEqualTo("Camisa básica");
        assertThat(p.getColors()).containsExactly("Rojo", "Azul");
    }

    @Test
    void create_sinProductosPrevios_empiezaEnPosicion1() throws IOException {
        when(repository.findFirstByOrderByPositionDesc()).thenReturn(Optional.empty());
        when(repository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));

        assertThat(service.create(form()).getPosition()).isEqualTo(1);
    }

    @Test
    void get_idInexistente_lanza404() {
        when(repository.findById("nope")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> service.get("nope"));

        assertThat(ex.getStatusCode().value()).isEqualTo(404);
    }

    @Test
    void toggleActive_invierteElEstado() {
        Product p = Product.builder().id("p1").active(true).build();
        when(repository.findById("p1")).thenReturn(Optional.of(p));

        service.toggleActive("p1");

        assertThat(p.isActive()).isFalse();
        verify(repository).save(p);
    }

    @Test
    void delete_borraImagenYDocumento() {
        Product p = Product.builder().id("p1").imageUrl("/uploads/products/x.jpg").build();
        when(repository.findById("p1")).thenReturn(Optional.of(p));

        service.delete("p1");

        verify(images).delete("/uploads/products/x.jpg");
        verify(repository).deleteById("p1");
    }

    @Test
    void update_reemplazaImagenCuandoSubenUnaNueva() throws IOException {
        Product p = Product.builder().id("p1").imageUrl("/uploads/products/vieja.jpg").build();
        when(repository.findById("p1")).thenReturn(Optional.of(p));
        when(images.save(any())).thenReturn("/uploads/products/nueva.jpg");
        when(repository.save(any(Product.class))).thenAnswer(i -> i.getArgument(0));

        Product r = service.update("p1", form());

        assertThat(r.getImageUrl()).isEqualTo("/uploads/products/nueva.jpg");
        verify(images).delete("/uploads/products/vieja.jpg");
    }

    @Test
    void categories_devuelveSinRepetir() {
        when(repository.findAll(any(org.springframework.data.domain.Sort.class))).thenReturn(List.of(
                Product.builder().category("A").build(),
                Product.builder().category("A").build(),
                Product.builder().category("B").build()));

        assertThat(service.categories()).containsExactly("A", "B");
    }
}
