package com.colima.pim;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestServiceTokens.class})
@SpringBootTest
class PimApplicationTest {

    @Test
    void contextLoads() {
    }

}
