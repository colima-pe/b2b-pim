package com.colima.pim.model;

import com.colima.pim.model.enums.ReservationStatus;

import java.math.BigDecimal;
import java.util.List;

public record Reservation(String orderId, ReservationStatus status, List<Line> lines) {

    public record Line(long productId, String sku, String name, int quantity, BigDecimal unitPrice) {
    }
}
