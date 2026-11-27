package cl.hotelsol.backend.service;

import cl.hotelsol.backend.exception.RecursoNoEncontradoException;
import cl.hotelsol.backend.exception.ReglaNegocioException;
import cl.hotelsol.backend.model.Categoria;
import cl.hotelsol.backend.repository.CategoriaRepository;
import cl.hotelsol.backend.repository.HabitacionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final HabitacionRepository habitacionRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, HabitacionRepository habitacionRepository) {
        this.categoriaRepository = categoriaRepository;
        this.habitacionRepository = habitacionRepository;
    }

    public List<Categoria> listar() {
        return categoriaRepository.findAll();
    }

    public Categoria obtener(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Categoría no encontrada: " + id));
    }

    @Transactional
    public Categoria crear(Categoria categoria) {
        if (categoriaRepository.existsByNombre(categoria.getNombre())) {
            throw new ReglaNegocioException("Ya existe una categoría con ese nombre", true);
        }
        categoria.setId(null);
        return categoriaRepository.save(categoria);
    }

    @Transactional
    public Categoria actualizar(Long id, Categoria datos) {
        Categoria categoria = obtener(id);
        if (!categoria.getNombre().equals(datos.getNombre()) && categoriaRepository.existsByNombre(datos.getNombre())) {
            throw new ReglaNegocioException("Ya existe una categoría con ese nombre", true);
        }
        categoria.setNombre(datos.getNombre());
        categoria.setDescripcion(datos.getDescripcion());
        return categoriaRepository.save(categoria);
    }

    @Transactional
    public void eliminar(Long id) {
        Categoria categoria = obtener(id);
        if (habitacionRepository.existsByCategoriaId(id)) {
            throw new ReglaNegocioException("No se puede eliminar: hay habitaciones de esta categoría", true);
        }
        categoriaRepository.delete(categoria);
    }
}
