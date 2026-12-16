package SIGEC.gt.infrastructure.persistence.jpa;

import SIGEC.gt.core.application.port.StudentRepository;
import SIGEC.gt.core.domain.Student;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public class JpaStudentRepositoryAdapter implements StudentRepository {
    private final JpaStudentRepository repository;

    public JpaStudentRepositoryAdapter(JpaStudentRepository repository) {
        this.repository = repository;
    }

    @Override
    public Student save(Student student) {
        StudentEntity saved = repository.save(new StudentEntity(student.carnet(), student.nombre(), student.correo()));
        return new Student(saved.id(), saved.carnet(), saved.nombre(), saved.correo());
    }

    @Override
    public Optional<Student> findById(Long id) {
        return repository.findById(id).map(entity -> new Student(entity.id(), entity.carnet(), entity.nombre(), entity.correo()));
    }

    @Override
    public boolean existsByCarnet(String carnet) {
        return repository.existsByCarnetIgnoreCase(carnet);
    }
}
