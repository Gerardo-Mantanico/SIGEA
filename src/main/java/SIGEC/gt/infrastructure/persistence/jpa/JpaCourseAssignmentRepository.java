package SIGEC.gt.infrastructure.persistence.jpa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;

public interface JpaCourseAssignmentRepository extends JpaRepository<CourseAssignmentEntity, Long> {
    boolean existsByStudent_IdAndCourse_Id(Long studentId, Long courseId);

    @Query("select a from CourseAssignmentEntity a join fetch a.course where a.student.id = :studentId order by a.assignedAt")
    List<CourseAssignmentEntity> findByStudentId(@Param("studentId") Long studentId);

    @Query("select a from CourseAssignmentEntity a join fetch a.student join a.course c where lower(c.codigo) = lower(:code) and a.assignedAt >= :from and a.assignedAt < :to order by a.assignedAt")
    List<CourseAssignmentEntity> findByCourseCodeAndDateRange(@Param("code") String code,
                                                                @Param("from") Instant from,
                                                                @Param("to") Instant to);
}
