package com.amatista.tienda.service;

import com.amatista.tienda.model.Product;
import com.amatista.tienda.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock ProductRepository repository;
    @InjectMocks ProductService service;

    private Product p(String id, String category) {
        return Product.builder().id(id).category(category).name(id).priceUnit(1000).build();
    }

    @Test
    void listActive_devuelveLoQueEntregaElRepositorio() {
        List<Product> activos = List.of(p("a", "Camisas"), p("b", "Gorras"));
        when(repository.findByActiveTrueOrderByPositionAsc()).thenReturn(activos);

        assertThat(service.listActive()).containsExactlyElementsOf(activos);
    }

    @Test
    void groupedByCategory_agrupaYConservaElOrden() {
        when(repository.findByActiveTrueOrderByPositionAsc())
                .thenReturn(List.of(p("a", "Camisas"), p("b", "Gorras"), p("c", "Camisas")));

        Map<String, List<Product>> grupos = service.groupedByCategory();

        assertThat(grupos.keySet()).containsExactly("Camisas", "Gorras");
        assertThat(grupos.get("Camisas")).hasSize(2);
    }
}
