package SIGEC.gt.core.application.port;

import SIGEC.gt.core.domain.Student;
import java.util.Optional;

public interface StudentRepository {
    Student save(Student student);
    Optional<Student> findById(Long id);
    boolean existsByCarnet(String carnet);
}
