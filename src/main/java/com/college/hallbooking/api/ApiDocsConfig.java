package com.college.hallbooking.api;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Title and description shown at the top of the Swagger page
@Configuration
public class ApiDocsConfig {

    @Bean
    public OpenAPI hallBookingApi() {
        return new OpenAPI().info(new Info()
                .title("Function Hall Booking API")
                .version("v1")
                .description("Check halls, free dates and prices, and see your bookings. Read-only JSON API."));
    }
}
