package cl.hotelsol.backend.service;

import cl.hotelsol.backend.dto.*;
import cl.hotelsol.backend.exception.RecursoNoEncontradoException;
import cl.hotelsol.backend.exception.ReglaNegocioException;
import cl.hotelsol.backend.exception.TokenInvalidoException;
import cl.hotelsol.backend.model.Rol;
import cl.hotelsol.backend.model.Usuario;
import cl.hotelsol.backend.repository.UsuarioRepository;
import cl.hotelsol.backend.security.JwtService;
import io.jsonwebtoken.JwtException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registro, inicio de sesión y renovación de tokens. */
@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtService jwtService) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    /** Los usuarios que se registran desde la tienda siempre quedan con rol CLIENTE. */
    @Transactional
    public AuthResponse registrar(RegistroRequest req) {
        if (usuarioRepository.existsByCorreo(req.correo())) {
            throw new ReglaNegocioException("Ya existe una cuenta con ese correo", true);
        }
        Usuario u = new Usuario(req.nombre(), req.correo(), passwordEncoder.encode(req.clave()), Rol.CLIENTE);
        return tokensPara(usuarioRepository.save(u));
    }

    /** Verifica correo y contraseña (BCrypt) y entrega los tokens. */
    public AuthResponse login(LoginRequest req) {
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(req.correo(), req.clave()));
        return tokensPara(buscar(req.correo()));
    }

    /** Entrega un access token nuevo a partir de un refresh token válido. */
    public AuthResponse refrescar(String refreshToken) {
        String correo;
        try {
            correo = jwtService.obtenerCorreo(refreshToken, JwtService.TIPO_REFRESH);
        } catch (JwtException | IllegalArgumentException e) {
            throw new TokenInvalidoException("Refresh token inválido o vencido");
        }
        Usuario u = buscar(correo);
        if (!u.isActivo()) {
            throw new TokenInvalidoException("Usuario desactivado");
        }
        return tokensPara(u);
    }

    public UsuarioResponse perfil(String correo) {
        return UsuarioResponse.de(buscar(correo));
    }

    private Usuario buscar(String correo) {
        return usuarioRepository.findByCorreo(correo)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado"));
    }

    private AuthResponse tokensPara(Usuario u) {
        return new AuthResponse(
                jwtService.generarAccessToken(u),
                jwtService.generarRefreshToken(u),
                "Bearer",
                jwtService.getExpiracionSegundos(),
                UsuarioResponse.de(u));
    }
}
