package com.colima.pim.controller;

import com.colima.pim.model.Reservation;
import com.colima.pim.model.ReservationRequest;
import com.colima.pim.service.ReservationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reservations/{orderId}")
class ReservationController {

    private static final String ORDER_ID = "CRT\\.[A-Z]{2}\\.[0-9]{8}";

    private final ReservationService reservations;

    ReservationController(ReservationService reservations) {
        this.reservations = reservations;
    }

    @PutMapping
    Reservation reserve(
            @PathVariable @Pattern(regexp = ORDER_ID) String orderId,
            @Valid @RequestBody ReservationRequest request) {
        return reservations.reserve(orderId, request);
    }

    @PostMapping("/commit")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void commit(@PathVariable @Pattern(regexp = ORDER_ID) String orderId) {
        reservations.commit(orderId);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void release(@PathVariable @Pattern(regexp = ORDER_ID) String orderId) {
        reservations.release(orderId);
    }
}
