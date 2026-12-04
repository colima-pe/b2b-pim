package com.colima.pim.service;

import com.colima.pim.model.Brand;
import com.colima.pim.model.ProductPage;
import com.colima.pim.repository.CatalogRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;

class CatalogServiceTest {

    private final CatalogRepository catalog = mock(CatalogRepository.class);
    private final CatalogService service = new CatalogService(catalog);

    // Computes the offset and total pages from the requested page
    @Test
    void computesOffsetAndTotalPages() {
        given(catalog.countActiveProducts(1, null)).willReturn(41L);
        given(catalog.findActiveProducts(1, null, 20, 40)).willReturn(List.of());

        ProductPage page = service.listProducts(1, null, 2, 20);

        assertThat(page.totalPages()).isEqualTo(3);
        then(catalog).should().findActiveProducts(1, null, 20, 40);
    }

    // Returns the active brands from the repository
    @Test
    void listsTheActiveBrands() {
        List<Brand> brands = List.of(new Brand(1, "Cumbre"));
        given(catalog.findActiveBrands()).willReturn(brands);

        List<Brand> result = service.listBrands();

        assertThat(result).isEqualTo(brands);
    }

    // An empty result has no pages
    @Test
    void hasNoPagesWhenEmpty() {
        ProductPage page = service.listProducts(1, 7L, 0, 20);

        assertThat(page.totalPages()).isZero();
    }
}
