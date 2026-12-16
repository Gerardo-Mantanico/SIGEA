package SIGEC.gt.core.application.port;

import SIGEC.gt.core.domain.AssignedStudent;
import java.time.Instant;
import java.util.List;

public interface AssignmentRepository {
    boolean existsByStudentAndCourse(Long studentId, Long courseId);
    void save(Long studentId, Long courseId, Instant assignedAt);
    List<AssignedStudent> findCoursesForStudent(Long studentId);
    List<AssignedStudent> findStudentsByCourseAndDateRange(String courseCode, Instant from, Instant to);
}
