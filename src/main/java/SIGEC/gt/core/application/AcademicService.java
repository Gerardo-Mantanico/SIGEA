package SIGEC.gt.core.application;

import SIGEC.gt.core.application.port.CourseRepository;
import SIGEC.gt.core.application.port.IdGenerator;
import SIGEC.gt.core.application.port.StudentRepository;
import SIGEC.gt.core.domain.Course;
import SIGEC.gt.core.domain.Student;

import java.util.List;

public class AcademicService {
    private final StudentRepository students;
    private final CourseRepository courses;
    private final IdGenerator studentIds;
    private final IdGenerator courseIds;

    public AcademicService(StudentRepository students, CourseRepository courses,
                           IdGenerator studentIds, IdGenerator courseIds) {
        this.students = students;
        this.courses = courses;
        this.studentIds = studentIds;
        this.courseIds = courseIds;
    }

    public synchronized Student registerStudent(String carnet, String nombre, String correo) {
        if (students.existsByCarnet(carnet)) {
            throw new BusinessException("DUPLICATE_CARNET", "El carné ya está registrado");
        }
        return students.save(new Student(studentIds.nextId(), carnet, nombre, correo));
    }

    public synchronized Course registerCourse(String codigo, String nombre, int cupo) {
        if (courses.existsByCodigo(codigo)) {
            throw new BusinessException("DUPLICATE_COURSE_CODE", "El código del curso ya está registrado");
        }
        return courses.save(new Course(courseIds.nextId(), codigo, nombre, cupo));
    }

    public synchronized void assignCourse(AssignCourseCommand command) {
        Student student = students.findById(command.studentId())
                .orElseThrow(() -> new NotFoundException("STUDENT_NOT_FOUND", "El estudiante no existe"));
        Course course = courses.findById(command.courseId())
                .orElseThrow(() -> new NotFoundException("COURSE_NOT_FOUND", "El curso no existe"));
        if (student.hasCourse(course.id())) {
            throw new BusinessException("COURSE_ALREADY_ASSIGNED", "El estudiante ya está inscrito en el curso");
        }
        if (!course.hasCapacity()) {
            throw new BusinessException("COURSE_FULL", "El curso no tiene cupos disponibles");
        }
        student.enroll(course.id());
        course.reserveSeat();
    }

    public List<Course> coursesForStudent(Long studentId) {
        Student student = students.findById(studentId)
                .orElseThrow(() -> new NotFoundException("STUDENT_NOT_FOUND", "El estudiante no existe"));
        return student.courseIds().stream().map(courses::findById).flatMap(java.util.Optional::stream).toList();
    }
}
