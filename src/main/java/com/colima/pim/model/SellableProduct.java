package com.colima.pim.model;

import java.math.BigDecimal;

public record SellableProduct(BigDecimal price, int minQuantity) {
}
