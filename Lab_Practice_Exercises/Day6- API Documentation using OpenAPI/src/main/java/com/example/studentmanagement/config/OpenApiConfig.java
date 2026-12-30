package com.example.studentmanagement.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI studentManagementOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Student Management REST API")
                        .version("1.0.0")
                        .description("API documentation for Student Management CRUD, JPA queries, pagination, relationships, validation, and exception handling.")
                        .contact(new Contact()
                                .name("Student Management Team")
                                .email("support@example.com")));
    }
}
