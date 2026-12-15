package br.com.docschema.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class DocSchemaApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(DocSchemaApiApplication.class, args);
    }
}
