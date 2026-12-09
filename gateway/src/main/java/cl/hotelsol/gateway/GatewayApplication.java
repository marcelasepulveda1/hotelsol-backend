package cl.hotelsol.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * API Gateway de HotelSol.
 * Es la única puerta de entrada para el frontend: recibe las peticiones con alias
 * (por ejemplo /hotelsol/catalogo) y las reenvía a la ruta real del backend
 * (/api/v1/habitaciones). Las rutas se configuran en application.yml.
 */
@SpringBootApplication
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
