package com.colima.pim.application;

import com.colima.pim.domain.CatalogRepository;
import com.colima.pim.domain.Product;
import com.colima.pim.domain.ProductPage;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ListProducts {

    private final CatalogRepository catalog;

    public ListProducts(CatalogRepository catalog) {
        this.catalog = catalog;
    }

    public ProductPage execute(Long brandId, int page, int size) {
        long total = catalog.countActiveProducts(brandId);
        List<Product> items = catalog.findActiveProducts(brandId, size, (long) page * size);
        return ProductPage.of(items, page, size, total);
    }
}
