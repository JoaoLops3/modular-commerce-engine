package org.example.projeto;

import org.springframework.boot.SpringApplication;

public class TestProjetoApplication {

    public static void main(String[] args) {
        SpringApplication.from(ProjetoApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
