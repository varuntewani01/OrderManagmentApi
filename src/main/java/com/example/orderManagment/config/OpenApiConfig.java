package com.example.orderManagment.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Order Management API",
                version = "2.0",
                description = "REST APIs for creating, retrieving, updating and managing orders"
        )
)
public class OpenApiConfig {


}
