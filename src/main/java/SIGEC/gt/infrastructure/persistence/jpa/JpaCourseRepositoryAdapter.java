package SIGEC.gt.infrastructure.persistence.jpa;

import SIGEC.gt.core.application.port.CourseRepository;
import SIGEC.gt.core.domain.Course;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public class JpaCourseRepositoryAdapter implements CourseRepository {
    private final JpaCourseRepository repository;

    public JpaCourseRepositoryAdapter(JpaCourseRepository repository) {
        this.repository = repository;
    }

    @Override
    public Course save(Course course) {
        CourseEntity saved = repository.save(new CourseEntity(course.codigo(), course.nombre(), course.cupo()));
        return toDomain(saved);
    }

    @Override
    public Optional<Course> findById(Long id) {
        return repository.findById(id).map(this::toDomain);
    }

    @Override
    public Optional<Course> findByCodigo(String codigo) {
        return repository.findByCodigoIgnoreCase(codigo).map(this::toDomain);
    }

    @Override
    public boolean existsByCodigo(String codigo) {
        return repository.existsByCodigoIgnoreCase(codigo);
    }

    @Override
    public boolean decrementAvailableSeats(Long courseId) {
        return repository.decrementAvailableSeats(courseId) == 1;
    }

    private Course toDomain(CourseEntity entity) {
        return new Course(entity.id(), entity.codigo(), entity.nombre(), entity.cupoTotal(),
                entity.cupoTotal() - entity.cuposDisponibles());
    }
}
