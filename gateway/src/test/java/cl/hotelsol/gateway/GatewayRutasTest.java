package cl.hotelsol.gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

/**
 * Prueba el gateway contra un backend falso que responde con la ruta que recibió.
 * Así se comprueba que cada alias público llega a la ruta real /api/v1/... del backend.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GatewayRutasTest {

    private static final HttpServer BACKEND_FALSO = iniciarBackendFalso();

    @Autowired
    private WebTestClient cliente;

    @DynamicPropertySource
    static void apuntarAlBackendFalso(DynamicPropertyRegistry registro) {
        registro.add("backend.url", () -> "http://localhost:" + BACKEND_FALSO.getAddress().getPort());
    }

    @AfterAll
    static void apagar() {
        BACKEND_FALSO.stop(0);
    }

    @ParameterizedTest(name = "{0} → {1}")
    @CsvSource({
            "/hotelsol/cuentas/login,          /api/v1/auth/login",
            "/hotelsol/catalogo,               /api/v1/habitaciones",
            "/hotelsol/catalogo/5,             /api/v1/habitaciones/5",
            "/hotelsol/tipos,                  /api/v1/categorias",
            "/hotelsol/extras,                 /api/v1/servicios",
            "/hotelsol/ventas/3/cancelar,      /api/v1/reservas/3/cancelar",
            "/hotelsol/informes/ventas,        /api/v1/reportes/ventas",
            "/hotelsol/personas/2,             /api/v1/usuarios/2"
    })
    void cadaAliasLlegaALaRutaRealDelBackend(String alias, String rutaReal) {
        // Arrange + Act: el frontend llama al alias
        cliente.get().uri(alias).exchange()
                // Assert: el backend recibió la ruta interna y el gateway marcó la respuesta
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-HotelSol-Gateway", "activo")
                .expectBody(String.class).isEqualTo(rutaReal);
    }

    @Test
    void conservaLosParametrosDeLaUrl() {
        cliente.get().uri("/hotelsol/catalogo/disponibles?checkIn=2026-12-20&checkOut=2026-12-22").exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .isEqualTo("/api/v1/habitaciones/disponibles?checkIn=2026-12-20&checkOut=2026-12-22");
    }

    @Test
    void lasRutasInternasNoQuedanExpuestas() {
        // Llamar directo a /api/v1 a través del gateway no funciona: solo existen los alias
        cliente.get().uri("/api/v1/habitaciones").exchange().expectStatus().isNotFound();
        cliente.get().uri("/hotelsol/habitaciones").exchange().expectStatus().isNotFound();
    }

    @Test
    void dejaPasarLaDocumentacionSwagger() {
        cliente.get().uri("/v3/api-docs").exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("/v3/api-docs");
    }

    /** Backend falso: responde 200 con la ruta (y query) que le llegó. */
    private static HttpServer iniciarBackendFalso() {
        try {
            HttpServer servidor = HttpServer.create(new InetSocketAddress(0), 0);
            servidor.createContext("/", intercambio -> {
                String query = intercambio.getRequestURI().getRawQuery();
                String ruta = intercambio.getRequestURI().getPath() + (query == null ? "" : "?" + query);
                byte[] cuerpo = ruta.getBytes(StandardCharsets.UTF_8);
                intercambio.sendResponseHeaders(200, cuerpo.length);
                try (OutputStream salida = intercambio.getResponseBody()) {
                    salida.write(cuerpo);
                }
            });
            servidor.start();
            return servidor;
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo iniciar el backend falso", e);
        }
    }
}
