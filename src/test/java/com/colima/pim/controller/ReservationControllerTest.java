package com.colima.pim.controller;

import com.colima.pim.TestContracts;
import com.colima.pim.TestServiceTokens;
import com.colima.pim.TestcontainersConfiguration;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestServiceTokens.class})
@SpringBootTest
@AutoConfigureMockMvc
class ReservationControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Test
    void reservesOnceAndReturnsTheStockOnRelease() throws Exception {
        int before = stock("CEM-001");

        reserve("CRT.PE.00000001", "CEM-001", 10)
                .andExpect(status().isOk())
                .andExpect(TestContracts.matchesReservations())
                .andExpect(jsonPath("$.lines[0].unitPrice").value(29.5));
        reserve("CRT.PE.00000001", "CEM-001", 10).andExpect(status().isOk());
        assertThat(stock("CEM-001")).isEqualTo(before - 10);

        send(delete("/api/v1/reservations/CRT.PE.00000001")).andExpect(status().isNoContent());
        send(delete("/api/v1/reservations/CRT.PE.00000001")).andExpect(status().isNoContent());
        assertThat(stock("CEM-001")).isEqualTo(before);
    }

    @Test
    void keepsACommittedReservation() throws Exception {
        reserve("CRT.PE.00000002", "CEM-002", 10).andExpect(status().isOk());

        send(post("/api/v1/reservations/CRT.PE.00000002/commit")).andExpect(status().isNoContent());
        send(post("/api/v1/reservations/CRT.PE.00000002/commit")).andExpect(status().isNoContent());

        send(delete("/api/v1/reservations/CRT.PE.00000002"))
                .andExpect(status().isConflict())
                .andExpect(TestContracts.matchesReservations());
    }

    @Test
    void rejectsAReservationThatArrivesAfterItsRelease() throws Exception {
        send(delete("/api/v1/reservations/CRT.PE.00000003")).andExpect(status().isNoContent());

        reserve("CRT.PE.00000003", "CEM-001", 10).andExpect(jsonPath("$.reason").value("INVALID_STATE"));
        send(post("/api/v1/reservations/CRT.PE.00000003/commit")).andExpect(status().isConflict());
        send(post("/api/v1/reservations/CRT.PE.00000099/commit")).andExpect(status().isConflict());
    }

    @Test
    void takesNothingWhenOneLineCannotBeServed() throws Exception {
        int before = stock("CEM-001");
        String lines = "{\"productId\":%d,\"quantity\":10},{\"productId\":%d,\"quantity\":100000}"
                .formatted(productId("CEM-001"), productId("TUB-001"));

        send(body("CRT.PE.00000004", lines))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.reason").value("INSUFFICIENT_STOCK"));

        assertThat(stock("CEM-001")).isEqualTo(before);
    }

    @Test
    void rejectsSmallQuantitiesAndUnavailableProducts() throws Exception {
        reserve("CRT.PE.00000005", "CEM-001", 1).andExpect(jsonPath("$.reason").value("BELOW_MIN_QUANTITY"));
        reserve("CRT.PE.00000006", "TUB-003", 10).andExpect(jsonPath("$.reason").value("PRODUCT_UNAVAILABLE"));
        reserve("bad-id", "CEM-001", 10).andExpect(status().isBadRequest());
    }

    // Ten simultaneous orders compete for stock that only covers five
    @Test
    void neverOversellsUnderSimultaneousOrders() throws Exception {
        int before = stock("CEM-001");
        setStock("CEM-001", 50);
        List<Callable<Integer>> orders = IntStream.range(0, 10)
                .<Callable<Integer>>mapToObj(i -> () -> reserve("CRT.PE.000001%02d".formatted(i), "CEM-001", 10)
                        .andReturn().getResponse().getStatus())
                .toList();

        try (ExecutorService executor = Executors.newFixedThreadPool(orders.size())) {
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> result : executor.invokeAll(orders)) {
                statuses.add(result.get());
            }

            assertThat(statuses).filteredOn(status -> status == 200).hasSize(5);
            assertThat(statuses).filteredOn(status -> status == 409).hasSize(5);
            assertThat(stock("CEM-001")).isZero();
        } finally {
            setStock("CEM-001", before);
        }
    }

    @Test
    void onlyAllowsTheReservationScope() throws Exception {
        mvc.perform(delete("/api/v1/reservations/CRT.PE.00000007")
                        .header("Authorization", "Bearer " + TestServiceTokens.bffToken()))
                .andExpect(status().isForbidden());
    }

    private ResultActions reserve(String orderId, String sku, int quantity) throws Exception {
        return send(body(orderId, "{\"productId\":%d,\"quantity\":%d}".formatted(productId(sku), quantity)));
    }

    private MockHttpServletRequestBuilder body(String orderId, String lines) {
        long siteId = jdbc.sql("SELECT id FROM site WHERE name = 'Barranca'").query(Long.class).single();
        return put("/api/v1/reservations/" + orderId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"siteId\":%d,\"lines\":[%s]}".formatted(siteId, lines));
    }

    private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + TestServiceTokens.omsToken()));
    }

    private long productId(String sku) {
        return jdbc.sql("SELECT id FROM product WHERE sku = ?").param(sku).query(Long.class).single();
    }

    private void setStock(String sku, int stock) {
        jdbc.sql("UPDATE site_stock SET stock = ? WHERE product_id = ? AND site_id = (SELECT id FROM site WHERE name = 'Barranca')")
                .params(stock, productId(sku))
                .update();
    }

    private int stock(String sku) {
        return jdbc.sql("""
                        SELECT ss.stock FROM site_stock ss JOIN site s ON s.id = ss.site_id
                        WHERE s.name = 'Barranca' AND ss.product_id = ?
                        """)
                .param(productId(sku)).query(Integer.class).single();
    }
}
