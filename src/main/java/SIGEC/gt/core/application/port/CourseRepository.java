package SIGEC.gt.core.application.port;

import SIGEC.gt.core.domain.Course;
import java.util.Optional;

public interface CourseRepository {
    Course save(Course course);
    Optional<Course> findById(Long id);
    Optional<Course> findByCodigo(String codigo);
    boolean existsByCodigo(String codigo);
    boolean decrementAvailableSeats(Long courseId);
}
