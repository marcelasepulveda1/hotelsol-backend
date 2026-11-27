package cl.hotelsol.backend.security;

import cl.hotelsol.backend.model.Rol;
import cl.hotelsol.backend.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Pruebas de generación, verificación y renovación de tokens. */
class JwtServiceTest {

    private static final String SECRETO = "SG90ZWxTb2wtRnVsbHN0YWNrSUktRVAzLWNsYXZlLXNlY3JldGEtSldULTIwMjY=";

    private final JwtService jwtService = new JwtService(SECRETO, 3_600_000, 604_800_000);
    private final Usuario admin = new Usuario("Administrador", "admin@hotelsol.cl", "x", Rol.ADMIN);

    @Test
    void elAccessTokenContieneCorreoYRol() {
        String token = jwtService.generarAccessToken(admin);
        Claims claims = jwtService.validar(token);

        assertThat(claims.getSubject()).isEqualTo("admin@hotelsol.cl");
        assertThat(claims.get("rol", String.class)).isEqualTo("ADMIN");
        assertThat(jwtService.obtenerCorreo(token, JwtService.TIPO_ACCESS)).isEqualTo("admin@hotelsol.cl");
    }

    @Test
    void elRefreshTokenNoSirveComoAccessToken() {
        String refresh = jwtService.generarRefreshToken(admin);

        assertThat(jwtService.obtenerCorreo(refresh, JwtService.TIPO_REFRESH)).isEqualTo("admin@hotelsol.cl");
        assertThatThrownBy(() -> jwtService.obtenerCorreo(refresh, JwtService.TIPO_ACCESS))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void unTokenModificadoEsRechazado() {
        String token = jwtService.generarAccessToken(admin);
        String alterado = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "BB" : "AA");

        assertThatThrownBy(() -> jwtService.validar(alterado)).isInstanceOf(JwtException.class);
    }

    @Test
    void unTokenVencidoEsRechazado() {
        JwtService expiraAlInstante = new JwtService(SECRETO, -1000, -1000);
        String token = expiraAlInstante.generarAccessToken(admin);

        assertThatThrownBy(() -> jwtService.validar(token)).isInstanceOf(JwtException.class);
    }
}
