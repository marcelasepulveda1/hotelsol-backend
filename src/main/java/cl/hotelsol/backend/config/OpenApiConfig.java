package cl.hotelsol.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Configura Swagger: título de la API y el botón "Authorize" para probar con el token JWT. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI hotelSolOpenApi() {
        final String esquema = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("API HotelSol")
                        .version("v1")
                        .description("API REST del sistema de reservas HotelSol (Fullstack II - EP3). "
                                + "Para probar rutas protegidas: haz login en /api/v1/auth/login, copia el accessToken "
                                + "y pégalo en el botón Authorize.")
                        .contact(new Contact().name("Marcela Sepúlveda Huircán").email("marc.sepulvedah@duocuc.cl")))
                .addSecurityItem(new SecurityRequirement().addList(esquema))
                .components(new Components().addSecuritySchemes(esquema, new SecurityScheme()
                        .name(esquema)
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")));
    }
}
