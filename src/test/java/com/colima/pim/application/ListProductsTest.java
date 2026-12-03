package com.colima.pim.application;

import com.colima.pim.domain.CatalogRepository;
import com.colima.pim.domain.ProductPage;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ListProductsTest {

    private final CatalogRepository catalog = mock(CatalogRepository.class);
    private final ListProducts listProducts = new ListProducts(catalog);

    @Test
    void computesOffsetAndTotalPages() {
        when(catalog.countActiveProducts(null)).thenReturn(41L);
        when(catalog.findActiveProducts(null, 20, 40)).thenReturn(List.of());

        ProductPage page = listProducts.execute(null, 2, 20);

        assertThat(page.totalPages()).isEqualTo(3);
        verify(catalog).findActiveProducts(null, 20, 40);
    }

    @Test
    void hasNoPagesWhenEmpty() {
        assertThat(listProducts.execute(7L, 0, 20).totalPages()).isZero();
    }
}
