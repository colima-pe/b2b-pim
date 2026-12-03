package com.colima.pim.domain;

import java.util.List;

public interface CatalogRepository {

    List<Brand> findActiveBrands();

    // A null brandId means all brands
    List<Product> findActiveProducts(Long brandId, int limit, long offset);

    long countActiveProducts(Long brandId);
}
