package com.colima.pim;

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

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class CatalogApiTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    JdbcClient jdbc;

    @Test
    void listsActiveBrandsByName() throws Exception {
        mvc.perform(get("/api/v1/brands"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("CampoVerde", "Cumbre", "Ferrum", "TuboAndes")));
    }

    @Test
    void hidesInactiveProductsAndBrands() throws Exception {
        mvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(8))
                .andExpect(jsonPath("$.items[*].sku", not(hasItem("TUB-003"))))
                .andExpect(jsonPath("$.items[*].sku", not(hasItem("RET-001"))));
    }

    @Test
    void filtersByBrandAndReturnsContractFields() throws Exception {
        long brandId = jdbc.sql("SELECT id FROM brand WHERE name = 'Cumbre'").query(Long.class).single();

        mvc.perform(get("/api/v1/products").param("brandId", String.valueOf(brandId)))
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
    void paginates() throws Exception {
        mvc.perform(get("/api/v1/products").param("page", "2").param("size", "3"))
                .andExpect(jsonPath("$.items", hasSize(2)))
                .andExpect(jsonPath("$.totalPages").value(3));
    }

    @Test
    void returnsEmptyPageForUnknownBrand() throws Exception {
        mvc.perform(get("/api/v1/products").param("brandId", "999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)))
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @ParameterizedTest
    @ValueSource(strings = {"brandId=0", "brandId=abc", "page=-1", "size=0", "size=101"})
    void rejectsInvalidParameters(String query) throws Exception {
        mvc.perform(get("/api/v1/products?" + query))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
