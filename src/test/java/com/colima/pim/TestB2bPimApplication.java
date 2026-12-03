package com.colima.pim;

import org.springframework.boot.SpringApplication;

public class TestB2bPimApplication {

    public static void main(String[] args) {
        SpringApplication.from(PimApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
