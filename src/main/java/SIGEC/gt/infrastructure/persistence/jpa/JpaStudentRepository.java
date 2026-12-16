package SIGEC.gt.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;

public interface JpaStudentRepository extends JpaRepository<StudentEntity, Long> {
    boolean existsByCarnetIgnoreCase(String carnet);
}
