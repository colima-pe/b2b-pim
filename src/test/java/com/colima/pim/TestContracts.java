package com.colima.pim;

import org.springframework.test.web.servlet.ResultMatcher;

import static com.atlassian.oai.validator.mockmvc.OpenApiValidationMatchers.openApi;

// Checks a request and its response against a contract in contracts/
public final class TestContracts {

    private static final String CATALOG = "contracts/pim-catalog.yaml";

    private TestContracts() {
    }

    public static ResultMatcher matchesCatalog() {
        return openApi().isValid(CATALOG);
    }
}
