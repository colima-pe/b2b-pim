package com.colima.pim;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import({TestcontainersConfiguration.class, TestServiceTokens.class})
@SpringBootTest
class B2bPimApplicationTests {

    @Test
    void contextLoads() {
    }

}
