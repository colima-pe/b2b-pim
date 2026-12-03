package com.colima.pim.application;

import com.colima.pim.domain.Brand;
import com.colima.pim.domain.CatalogRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ListBrands {

    private final CatalogRepository catalog;

    public ListBrands(CatalogRepository catalog) {
        this.catalog = catalog;
    }

    public List<Brand> execute() {
        return catalog.findActiveBrands();
    }
}
