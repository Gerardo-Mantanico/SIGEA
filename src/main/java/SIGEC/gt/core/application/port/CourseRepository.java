package SIGEC.gt.core.application.port;

import SIGEC.gt.core.domain.Course;
import java.util.Optional;

public interface CourseRepository {
    Course save(Course course);
    Optional<Course> findById(Long id);
    boolean existsByCodigo(String codigo);
}
