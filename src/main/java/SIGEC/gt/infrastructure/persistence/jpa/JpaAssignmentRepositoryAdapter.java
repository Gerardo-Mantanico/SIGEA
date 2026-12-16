package SIGEC.gt.infrastructure.persistence.jpa;

import SIGEC.gt.core.application.port.AssignmentRepository;
import SIGEC.gt.core.domain.AssignedStudent;
import org.springframework.stereotype.Repository;
import java.time.Instant;
import java.util.List;

@Repository
public class JpaAssignmentRepositoryAdapter implements AssignmentRepository {
    private final JpaCourseAssignmentRepository assignments;
    private final JpaStudentRepository students;
    private final JpaCourseRepository courses;

    public JpaAssignmentRepositoryAdapter(JpaCourseAssignmentRepository assignments,
                                          JpaStudentRepository students,
                                          JpaCourseRepository courses) {
        this.assignments = assignments;
        this.students = students;
        this.courses = courses;
    }

    @Override
    public boolean existsByStudentAndCourse(Long studentId, Long courseId) {
        return assignments.existsByStudent_IdAndCourse_Id(studentId, courseId);
    }

    @Override
    public void save(Long studentId, Long courseId, Instant assignedAt) {
        StudentEntity student = students.getReferenceById(studentId);
        CourseEntity course = courses.getReferenceById(courseId);
        assignments.save(new CourseAssignmentEntity(student, course, assignedAt));
    }

    @Override
    public List<AssignedStudent> findCoursesForStudent(Long studentId) {
        return assignments.findByStudentId(studentId).stream()
                .map(assignment -> new AssignedStudent(
                        assignment.course().id(), assignment.course().codigo(), assignment.course().nombre(),
                        "", assignment.assignedAt()))
                .toList();
    }

    @Override
    public List<AssignedStudent> findStudentsByCourseAndDateRange(String courseCode, Instant from, Instant to) {
        return assignments.findByCourseCodeAndDateRange(courseCode, from, to).stream()
                .map(assignment -> new AssignedStudent(
                        assignment.student().id(), assignment.student().carnet(), assignment.student().nombre(),
                        assignment.student().correo(), assignment.assignedAt()))
                .toList();
    }
}
