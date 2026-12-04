package com.colima.pim.controller;

import com.colima.pim.model.Brand;
import com.colima.pim.model.ProductPage;
import com.colima.pim.service.CatalogService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
class CatalogController {

    private static final Logger log = LoggerFactory.getLogger(CatalogController.class);

    private final CatalogService catalog;

    CatalogController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/brands")
    List<Brand> brands() {
        return catalog.listBrands();
    }

    @GetMapping("/products")
    ProductPage products(
            Authentication caller,
            @RequestParam @Min(1) long siteId,
            @RequestParam @Min(1) long storeId,
            @RequestParam(required = false) @Min(1) Long brandId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        log.info("Catalog request caller={} storeId={} siteId={}", caller.getName(), storeId, siteId);
        return catalog.listProducts(siteId, brandId, page, size);
    }
}
