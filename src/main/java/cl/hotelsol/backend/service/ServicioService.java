package cl.hotelsol.backend.service;

import cl.hotelsol.backend.exception.RecursoNoEncontradoException;
import cl.hotelsol.backend.exception.ReglaNegocioException;
import cl.hotelsol.backend.model.Servicio;
import cl.hotelsol.backend.repository.ServicioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ServicioService {

    private final ServicioRepository servicioRepository;

    public ServicioService(ServicioRepository servicioRepository) {
        this.servicioRepository = servicioRepository;
    }

    public List<Servicio> listar() {
        return servicioRepository.findAll();
    }

    public Servicio obtener(Long id) {
        return servicioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Servicio no encontrado: " + id));
    }

    @Transactional
    public Servicio crear(Servicio servicio) {
        if (servicioRepository.existsByCodigo(servicio.getCodigo())) {
            throw new ReglaNegocioException("Ya existe un servicio con el código " + servicio.getCodigo(), true);
        }
        servicio.setId(null);
        return servicioRepository.save(servicio);
    }

    @Transactional
    public Servicio actualizar(Long id, Servicio datos) {
        Servicio s = obtener(id);
        if (!s.getCodigo().equals(datos.getCodigo()) && servicioRepository.existsByCodigo(datos.getCodigo())) {
            throw new ReglaNegocioException("Ya existe un servicio con el código " + datos.getCodigo(), true);
        }
        s.setCodigo(datos.getCodigo());
        s.setNombre(datos.getNombre());
        s.setPrecio(datos.getPrecio());
        return servicioRepository.save(s);
    }

    @Transactional
    public void eliminar(Long id) {
        servicioRepository.delete(obtener(id));
    }
}
