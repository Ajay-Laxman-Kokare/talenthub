package com.talenthub.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI talentHubOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("TalentHub Recruitment CRM API")
                        .description("""
                                Multi-tenant recruitment management API.

                                Provides candidate management, job management,
                                applications, recruiter management,
                                tenant administration and authentication.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("TalentHub API Support")))
                .components(new Components()
                        .addSecuritySchemes(
                                "Bearer Authentication",
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description(
                                                "Enter the JWT access token obtained from /api/v1/auth/login."
                                        )
                        ));
    }
}
