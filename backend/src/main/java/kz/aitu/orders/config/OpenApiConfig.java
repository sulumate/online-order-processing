package kz.aitu.orders.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI orderFlowOpenApi(@Value("${info.app.version:2.0.0-SNAPSHOT}") String version) {
        return new OpenAPI()
                .info(new Info()
                        .title("OrderFlow API")
                        .version(version)
                        .description("Student-built order processing API with idempotency, compensation and outbox events.")
                        .contact(new Contact()
                                .name("Sulukhan Aizharykova")
                                .url("https://github.com/sulumate"))
                        .license(new License()
                                .name("MIT")
                                .url("https://opensource.org/license/mit")))
                .components(new Components().addSecuritySchemes(
                        "bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Access token returned by /api/v1/auth/login")));
    }
}
