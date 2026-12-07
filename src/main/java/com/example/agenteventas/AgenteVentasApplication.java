package com.example.agenteventas;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class AgenteVentasApplication {

    public static void main(String[] args) {

        // propiedad para evitar errores graficos
        System.setProperty("java.awt.headless", "true");
        SpringApplication.run(AgenteVentasApplication.class, args);
    }

}
