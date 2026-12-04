package com.colima.pim.controller;

import com.colima.pim.TestContracts;
import com.colima.pim.TestServiceTokens;
import com.colima.pim.TestcontainersConfiguration;
import com.colima.pim.model.MediaAsset;
import com.colima.pim.repository.MediaRepository;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestServiceTokens.class})
@SpringBootTest
@AutoConfigureMockMvc
class CatalogControllerTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Autowired
    MediaRepository media;

    @Test
    void listsActiveBrandsByName() throws Exception {
        send(get("/api/v1/brands"))
                .andExpect(status().isOk())
                .andExpect(TestContracts.matchesCatalog())
                .andExpect(jsonPath("$[*].name", contains("CampoVerde", "Cumbre", "Ferrum", "TuboAndes")));
    }

    @Test
    void hidesInactiveProductsAndBrands() throws Exception {
        send(products("Barranca"))
                .andExpect(status().isOk())
                .andExpect(TestContracts.matchesCatalog())
                .andExpect(jsonPath("$.totalItems").value(8))
                .andExpect(jsonPath("$.items[*].sku", not(hasItem("TUB-003"))))
                .andExpect(jsonPath("$.items[*].sku", not(hasItem("RET-001"))));
    }

    @Test
    void showsAssortmentAndStockOfTheSite() throws Exception {
        send(products("Lima"))
                .andExpect(jsonPath("$.totalItems").value(6))
                .andExpect(jsonPath("$.items[*].sku", not(hasItem("AGR-001"))))
                .andExpect(jsonPath("$.items[?(@.sku == 'CEM-001')].availableStock", contains(1000)));
    }

    @Test
    void filtersByBrandAndReturnsContractFields() throws Exception {
        long brandId = jdbc.sql("SELECT id FROM brand WHERE name = 'Cumbre'").query(Long.class).single();

        send(products("Barranca").param("brandId", String.valueOf(brandId)))
                .andExpect(jsonPath("$.items[*].sku", contains("CEM-002", "CEM-001")))
                .andExpect(jsonPath("$.items[0].description", nullValue()))
                .andExpect(jsonPath("$.items[0].imageUrl", nullValue()))
                .andExpect(jsonPath("$.items[1].brand.name").value("Cumbre"))
                .andExpect(jsonPath("$.items[1].category").value("Cemento"))
                .andExpect(jsonPath("$.items[1].price").value(29.5))
                .andExpect(jsonPath("$.items[1].minQuantity").value(10))
                .andExpect(jsonPath("$.items[1].availableStock").value(500));
    }

    @Test
    @Transactional
    void returnsTheImagePathOfAProduct() throws Exception {
        long productId = media.findProductIdWithoutImage("CEM-001").orElseThrow();
        UUID id = UUID.randomUUID();
        media.insert(new MediaAsset(id, "colima-public", "pim/products/1/a.webp", "image/webp", 3,
                "0".repeat(64), "a.webp"));
        media.assignProductImage(productId, id);

        send(products("Barranca"))
                .andExpect(TestContracts.matchesCatalog())
                .andExpect(jsonPath("$.items[?(@.sku == 'CEM-001')].imageUrl",
                        contains("/media/colima-public/pim/products/1/a.webp")));
    }

    @Test
    void paginates() throws Exception {
        send(products("Barranca").param("page", "2").param("size", "3"))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void returnsEmptyPageForUnknownBrandOrSite() throws Exception {
        send(products("Barranca").param("brandId", "999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(0));
        send(get("/api/v1/products?siteId=999999&storeId=15"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "storeId=15", "siteId=1", "siteId=0&storeId=15", "siteId=1&storeId=0",
            "siteId=1&storeId=15&brandId=0", "siteId=1&storeId=15&brandId=abc",
            "siteId=1&storeId=15&page=-1", "siteId=1&storeId=15&size=0", "siteId=1&storeId=15&size=101"})
    void rejectsInvalidParameters(String query) throws Exception {
        send(get("/api/v1/products?" + query))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    private MockHttpServletRequestBuilder products(String site) {
        long siteId = jdbc.sql("SELECT id FROM site WHERE name = ?").param(site).query(Long.class).single();
        return get("/api/v1/products").param("siteId", String.valueOf(siteId)).param("storeId", "15");
    }

    private ResultActions send(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + TestServiceTokens.bffToken()));
    }
}
