package com.colima.pim.service;

import com.colima.pim.model.Brand;
import com.colima.pim.model.Product;
import com.colima.pim.model.ProductPage;
import com.colima.pim.repository.CatalogRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CatalogService {

    private final CatalogRepository catalog;

    public CatalogService(CatalogRepository catalog) {
        this.catalog = catalog;
    }

    public List<Brand> listBrands() {
        return catalog.findActiveBrands();
    }

    public ProductPage listProducts(long siteId, Long brandId, int page, int size) {
        long total = catalog.countActiveProducts(siteId, brandId);
        List<Product> items = catalog.findActiveProducts(siteId, brandId, size, (long) page * size);
        return ProductPage.of(items, page, size, total);
    }
}
