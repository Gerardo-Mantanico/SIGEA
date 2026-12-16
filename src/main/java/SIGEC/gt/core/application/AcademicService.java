package SIGEC.gt.core.application;

import SIGEC.gt.core.application.port.CourseRepository;
import SIGEC.gt.core.application.port.AssignmentRepository;
import SIGEC.gt.core.application.port.StudentRepository;
import SIGEC.gt.core.domain.AssignedStudent;
import SIGEC.gt.core.domain.Course;
import SIGEC.gt.core.domain.Student;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

public class AcademicService {
    private final StudentRepository students;
    private final CourseRepository courses;
    private final AssignmentRepository assignments;

    public AcademicService(StudentRepository students, CourseRepository courses, AssignmentRepository assignments) {
        this.students = students;
        this.courses = courses;
        this.assignments = assignments;
    }

    public Student registerStudent(String carnet, String nombre, String correo) {
        if (students.existsByCarnet(carnet)) {
            throw new BusinessException("DUPLICATE_CARNET", "El carné ya está registrado");
        }
        return students.save(new Student(null, carnet, nombre, correo));
    }

    public Course registerCourse(String codigo, String nombre, int cupo) {
        if (courses.existsByCodigo(codigo)) {
            throw new BusinessException("DUPLICATE_COURSE_CODE", "El código del curso ya está registrado");
        }
        return courses.save(new Course(null, codigo, nombre, cupo));
    }

    @Transactional
    public void assignCourse(AssignCourseCommand command) {
        Student student = students.findById(command.studentId())
                .orElseThrow(() -> new NotFoundException("STUDENT_NOT_FOUND", "El estudiante no existe"));
        Course course = courses.findById(command.courseId())
                .orElseThrow(() -> new NotFoundException("COURSE_NOT_FOUND", "El curso no existe"));
        if (assignments.existsByStudentAndCourse(student.id(), course.id())) {
            throw new BusinessException("COURSE_ALREADY_ASSIGNED", "El estudiante ya está inscrito en el curso");
        }
        if (!courses.decrementAvailableSeats(course.id())) {
            throw new BusinessException("COURSE_FULL", "El curso no tiene cupos disponibles");
        }
        assignments.save(student.id(), course.id(), Instant.now());
    }

    public List<Course> coursesForStudent(Long studentId) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> new NotFoundException("STUDENT_NOT_FOUND", "El estudiante no existe"));
        return assignments.findCoursesForStudent(student.id()).stream()
                .map(assigned -> courses.findById(assigned.id()))
                .flatMap(java.util.Optional::stream)
                .toList();
    }

    public List<AssignedStudent> studentsForCourse(String code, Instant from, Instant to) {
        if (!from.isBefore(to)) {
            throw new BusinessException("INVALID_DATE_RANGE", "La fecha inicial debe ser anterior a la fecha final");
        }
        courses.findByCodigo(code)
                .orElseThrow(() -> new NotFoundException("COURSE_NOT_FOUND", "El curso no existe"));
        return assignments.findStudentsByCourseAndDateRange(code, from, to);
    }
}
