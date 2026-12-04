package com.colima.pim.service;

import com.colima.pim.model.ProductPage;
import com.colima.pim.repository.CatalogRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CatalogServiceTest {

    private final CatalogRepository catalog = mock(CatalogRepository.class);
    private final CatalogService service = new CatalogService(catalog);

    @Test
    void computesOffsetAndTotalPages() {
        when(catalog.countActiveProducts(1, null)).thenReturn(41L);
        when(catalog.findActiveProducts(1, null, 20, 40)).thenReturn(List.of());

        ProductPage page = service.listProducts(1, null, 2, 20);

        assertThat(page.totalPages()).isEqualTo(3);
        verify(catalog).findActiveProducts(1, null, 20, 40);
    }

    @Test
    void hasNoPagesWhenEmpty() {
        assertThat(service.listProducts(1, 7L, 0, 20).totalPages()).isZero();
    }
}
