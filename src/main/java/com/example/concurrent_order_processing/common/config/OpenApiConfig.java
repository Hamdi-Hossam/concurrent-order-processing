package com.example.concurrent_order_processing.common.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Concurrent Order Processing API",
                version = "1.0.0",
                description = """
                        Event-driven concurrent order processing system.

                        Features:
                        - JWT authentication
                        - Customer/Admin roles
                        - Product and inventory management
                        - Concurrent order processing
                        - Payment processing
                        - Kafka outbox pattern
                        - Notifications
                        - Admin reporting
                        """,
                contact = @Contact(
                        name = "Hamdi Hossam",
                        email = "hamdihossam461@gmail.com"
                )
        )
)
@SecurityScheme(
        name = "bearerAuth",
        description = "JWT authentication using Bearer token",
        scheme = "bearer",
        bearerFormat = "JWT",
        type = SecuritySchemeType.HTTP,
        in = SecuritySchemeIn.HEADER
)
public class OpenApiConfig {
}