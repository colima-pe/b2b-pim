package com.colima.pim.service;

import com.colima.pim.exception.ReservationRejectedException;
import com.colima.pim.exception.ReservationRejectedException.Reason;
import com.colima.pim.model.Reservation;
import com.colima.pim.model.ReservationRequest;
import com.colima.pim.model.SellableProduct;
import com.colima.pim.model.enums.ReservationStatus;
import com.colima.pim.repository.ReservationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

import static com.colima.pim.model.enums.ReservationStatus.COMMITTED;
import static com.colima.pim.model.enums.ReservationStatus.RELEASED;
import static com.colima.pim.model.enums.ReservationStatus.RESERVED;

@Service
public class ReservationService {

    private final ReservationRepository reservations;

    public ReservationService(ReservationRepository reservations) {
        this.reservations = reservations;
    }

    // All lines or none: a rejection rolls the whole reservation back
    @Transactional
    public Reservation reserve(String orderId, ReservationRequest request) {
        if (!reservations.create(orderId, request.siteId(), RESERVED)) {
            ReservationStatus status = reservations.lockStatus(orderId).orElseThrow();
            // A reservation arriving after its release must not take stock again
            if (status == RELEASED) {
                throw new ReservationRejectedException(Reason.INVALID_STATE);
            }
            return new Reservation(orderId, status, reservations.findLines(orderId));
        }
        // A fixed product order avoids deadlocks between simultaneous orders
        List<ReservationRequest.Line> lines = request.lines().stream()
                .sorted(Comparator.comparingLong(ReservationRequest.Line::productId))
                .toList();
        for (ReservationRequest.Line line : lines) {
            reserveLine(orderId, request.siteId(), line);
        }
        return new Reservation(orderId, RESERVED, reservations.findLines(orderId));
    }

    // The sale is final: the stock was already taken
    @Transactional
    public void commit(String orderId) {
        ReservationStatus status = reservations.lockStatus(orderId)
                .orElseThrow(() -> new ReservationRejectedException(Reason.INVALID_STATE));
        if (status == RELEASED) {
            throw new ReservationRejectedException(Reason.INVALID_STATE);
        }
        reservations.updateStatus(orderId, COMMITTED);
    }

    @Transactional
    public void release(String orderId) {
        // Releasing an unknown order blocks a late reservation
        if (reservations.create(orderId, null, RELEASED)) {
            return;
        }
        ReservationStatus status = reservations.lockStatus(orderId).orElseThrow();
        if (status == COMMITTED) {
            throw new ReservationRejectedException(Reason.INVALID_STATE);
        }
        if (status == RESERVED) {
            reservations.returnStock(orderId);
            reservations.updateStatus(orderId, RELEASED);
        }
    }

    private void reserveLine(String orderId, long siteId, ReservationRequest.Line line) {
        SellableProduct product = reservations.findSellable(line.productId())
                .filter(found -> reservations.isOffered(siteId, line.productId()))
                .orElseThrow(() -> new ReservationRejectedException(Reason.PRODUCT_UNAVAILABLE));
        if (line.quantity() < product.minQuantity()) {
            throw new ReservationRejectedException(Reason.BELOW_MIN_QUANTITY);
        }
        if (!reservations.takeStock(siteId, line.productId(), line.quantity())) {
            throw new ReservationRejectedException(Reason.INSUFFICIENT_STOCK);
        }
        reservations.addLine(orderId, line.productId(), line.quantity(), product.price());
    }
}
