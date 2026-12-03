package com.colima.pim.infrastructure.web;

import com.colima.pim.application.ListBrands;
import com.colima.pim.application.ListProducts;
import com.colima.pim.domain.Brand;
import com.colima.pim.domain.ProductPage;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
class CatalogController {

    private final ListBrands listBrands;
    private final ListProducts listProducts;

    CatalogController(ListBrands listBrands, ListProducts listProducts) {
        this.listBrands = listBrands;
        this.listProducts = listProducts;
    }

    @GetMapping("/brands")
    List<Brand> brands() {
        return listBrands.execute();
    }

    @GetMapping("/products")
    ProductPage products(
            @RequestParam(required = false) @Min(1) Long brandId,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return listProducts.execute(brandId, page, size);
    }
}
