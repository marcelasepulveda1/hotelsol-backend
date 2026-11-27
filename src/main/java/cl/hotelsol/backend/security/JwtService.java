package cl.hotelsol.backend.security;

import cl.hotelsol.backend.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

/**
 * Genera, firma y verifica los tokens JWT.
 * - Access token: dura poco (1 hora) y se envía en cada petición.
 * - Refresh token: dura más (7 días) y solo sirve para pedir un access token nuevo.
 */
@Service
public class JwtService {

    public static final String TIPO_ACCESS = "access";
    public static final String TIPO_REFRESH = "refresh";

    private final SecretKey clave;
    private final long expiracionMs;
    private final long refreshExpiracionMs;

    public JwtService(@Value("${jwt.secret}") String secretoBase64,
                      @Value("${jwt.expiracion-ms}") long expiracionMs,
                      @Value("${jwt.refresh-expiracion-ms}") long refreshExpiracionMs) {
        this.clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secretoBase64));
        this.expiracionMs = expiracionMs;
        this.refreshExpiracionMs = refreshExpiracionMs;
    }

    public String generarAccessToken(Usuario usuario) {
        return generar(usuario, TIPO_ACCESS, expiracionMs);
    }

    public String generarRefreshToken(Usuario usuario) {
        return generar(usuario, TIPO_REFRESH, refreshExpiracionMs);
    }

    private String generar(Usuario usuario, String tipo, long duracionMs) {
        Date ahora = new Date();
        return Jwts.builder()
                .subject(usuario.getCorreo())
                .claim("rol", usuario.getRol().name())
                .claim("nombre", usuario.getNombre())
                .claim("tipo", tipo)
                .issuedAt(ahora)
                .expiration(new Date(ahora.getTime() + duracionMs))
                .signWith(clave)
                .compact();
    }

    /** Verifica la firma y la expiración. Lanza JwtException si el token no es válido. */
    public Claims validar(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** Devuelve el correo si el token es válido y del tipo esperado; si no, lanza JwtException. */
    public String obtenerCorreo(String token, String tipoEsperado) {
        Claims claims = validar(token);
        if (!tipoEsperado.equals(claims.get("tipo", String.class))) {
            throw new JwtException("Tipo de token incorrecto");
        }
        return claims.getSubject();
    }

    public long getExpiracionSegundos() {
        return expiracionMs / 1000;
    }
}
