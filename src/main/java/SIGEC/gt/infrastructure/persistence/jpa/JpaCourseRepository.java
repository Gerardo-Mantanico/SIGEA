package SIGEC.gt.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface JpaCourseRepository extends JpaRepository<CourseEntity, Long> {
    Optional<CourseEntity> findByCodigoIgnoreCase(String codigo);
    boolean existsByCodigoIgnoreCase(String codigo);

    @Modifying
    @Query("update CourseEntity c set c.cuposDisponibles = c.cuposDisponibles - 1 where c.id = :id and c.cuposDisponibles > 0")
    int decrementAvailableSeats(@Param("id") Long id);
}
