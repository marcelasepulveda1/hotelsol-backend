package cl.hotelsol.backend.service;

import cl.hotelsol.backend.dto.UsuarioRequest;
import cl.hotelsol.backend.dto.UsuarioResponse;
import cl.hotelsol.backend.exception.RecursoNoEncontradoException;
import cl.hotelsol.backend.exception.ReglaNegocioException;
import cl.hotelsol.backend.model.Usuario;
import cl.hotelsol.backend.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Gestión de usuarios por parte del administrador. */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll().stream().map(UsuarioResponse::de).toList();
    }

    public UsuarioResponse obtener(Long id) {
        return UsuarioResponse.de(buscar(id));
    }

    @Transactional
    public UsuarioResponse crear(UsuarioRequest req) {
        if (usuarioRepository.existsByCorreo(req.correo())) {
            throw new ReglaNegocioException("Ya existe un usuario con ese correo", true);
        }
        if (req.clave() == null || req.clave().isBlank()) {
            throw new ReglaNegocioException("La contraseña es obligatoria al crear un usuario");
        }
        Usuario u = new Usuario(req.nombre(), req.correo(), passwordEncoder.encode(req.clave()), req.rol());
        u.setActivo(req.activo() == null || req.activo());
        return UsuarioResponse.de(usuarioRepository.save(u));
    }

    @Transactional
    public UsuarioResponse actualizar(Long id, UsuarioRequest req) {
        Usuario u = buscar(id);
        if (!u.getCorreo().equals(req.correo()) && usuarioRepository.existsByCorreo(req.correo())) {
            throw new ReglaNegocioException("Ya existe un usuario con ese correo", true);
        }
        u.setNombre(req.nombre());
        u.setCorreo(req.correo());
        u.setRol(req.rol());
        if (req.activo() != null) {
            u.setActivo(req.activo());
        }
        if (req.clave() != null && !req.clave().isBlank()) {
            u.setClave(passwordEncoder.encode(req.clave()));
        }
        return UsuarioResponse.de(usuarioRepository.save(u));
    }

    @Transactional
    public void eliminar(Long id, String correoActual) {
        Usuario u = buscar(id);
        if (u.getCorreo().equals(correoActual)) {
            throw new ReglaNegocioException("No puedes eliminar tu propio usuario");
        }
        // Se desactiva en vez de borrar, para no perder el historial de reservas.
        u.setActivo(false);
        usuarioRepository.save(u);
    }

    private Usuario buscar(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario no encontrado: " + id));
    }
}
