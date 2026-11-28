package cl.hotelsol.backend.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de integración: levantan la aplicación completa con H2 y prueban
 * los endpoints reales con cada rol (ADMIN, VENDEDOR, CLIENTE y sin sesión).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SeguridadIntegracionTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    private String token(String correo, String clave) throws Exception {
        String body = "{\"correo\":\"" + correo + "\",\"clave\":\"" + clave + "\"}";
        String json = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + mapper.readTree(json).get("accessToken").asText();
    }

    @Test
    void elCatalogoEsPublico() throws Exception {
        mvc.perform(get("/api/v1/habitaciones"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6));
    }

    @Test
    void loginConClaveIncorrectaDevuelve401() throws Exception {
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"admin@hotelsol.cl\",\"clave\":\"mala\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void crearHabitacionSinTokenDevuelve401() throws Exception {
        mvc.perform(post("/api/v1/habitaciones").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elAdminPuedeCrearYEliminarUnaHabitacion() throws Exception {
        String admin = token("admin@hotelsol.cl", "admin123");
        String body = """
                {"codigo":"HB099","descripcion":"Prueba","capacidad":2,"precio":50000,
                 "estado":"Disponible","oferta":false,"categoriaId":1}
                """;
        String json = mvc.perform(post("/api/v1/habitaciones").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("HB099"))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(json).get("id").asLong();

        mvc.perform(delete("/api/v1/habitaciones/" + id).header("Authorization", admin))
                .andExpect(status().isNoContent());
    }

    @Test
    void elVendedorVeReservasPeroNoPuedeCrearHabitaciones() throws Exception {
        String vendedor = token("vendedor@hotelsol.cl", "vendedor123");

        mvc.perform(get("/api/v1/reservas").header("Authorization", vendedor))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/habitaciones").header("Authorization", vendedor)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/usuarios").header("Authorization", vendedor))
                .andExpect(status().isForbidden());
    }

    @Test
    void elClienteReservaYSoloVeSusReservas() throws Exception {
        String cliente = token("juan@correo.cl", "juan123");
        LocalDate in = LocalDate.now().plusDays(60);
        String body = """
                {"habitacionId":4,"huesped":"Juan Pérez","checkIn":"%s","checkOut":"%s",
                 "servicios":[{"servicioId":1,"cantidad":2}]}
                """.formatted(in, in.plusDays(2));

        mvc.perform(post("/api/v1/reservas").header("Authorization", cliente)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.noches").value(2))
                .andExpect(jsonPath("$.total").value(144000)); // HB004 en oferta: 72.000 x 2 noches

        // La misma habitación en las mismas fechas ya no está disponible (sin sobreventa)
        mvc.perform(post("/api/v1/reservas").header("Authorization", cliente)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/v1/reservas/mis-reservas").header("Authorization", cliente))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/reservas").header("Authorization", cliente))
                .andExpect(status().isForbidden());
    }

    @Test
    void elRefreshTokenEntregaUnAccessTokenNuevo() throws Exception {
        String json = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"juan@correo.cl\",\"clave\":\"juan123\"}"))
                .andReturn().getResponse().getContentAsString();
        JsonNode login = mapper.readTree(json);

        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + login.get("refreshToken").asText() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        // Un access token no sirve como refresh token
        mvc.perform(post("/api/v1/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + login.get("accessToken").asText() + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerEstaDisponible() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }
}
