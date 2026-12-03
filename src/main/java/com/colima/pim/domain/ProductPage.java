package com.colima.pim.domain;

import java.util.List;

public record ProductPage(List<Product> items, int page, int size, long totalItems, int totalPages) {

    public static ProductPage of(List<Product> items, int page, int size, long totalItems) {
        int totalPages = Math.toIntExact((totalItems + size - 1) / size);
        return new ProductPage(items, page, size, totalItems, totalPages);
    }
}
