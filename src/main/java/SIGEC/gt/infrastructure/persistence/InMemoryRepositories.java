package SIGEC.gt.infrastructure.persistence;

import SIGEC.gt.core.application.port.CourseRepository;
import SIGEC.gt.core.application.port.StudentRepository;
import SIGEC.gt.core.domain.Course;
import SIGEC.gt.core.domain.Student;
import SIGEC.gt.core.application.port.IdGenerator;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryRepositories {
    private InMemoryRepositories() { }

    public static class Students implements StudentRepository, IdGenerator {
        private final AtomicLong ids = new AtomicLong();
        private final ConcurrentHashMap<Long, Student> data = new ConcurrentHashMap<>();
        public Student save(Student student) { data.put(student.id(), student); return student; }
        public Optional<Student> findById(Long id) { return Optional.ofNullable(data.get(id)); }
        public boolean existsByCarnet(String carnet) { return data.values().stream().anyMatch(s -> s.carnet().equalsIgnoreCase(carnet)); }
        public Long nextId() { return ids.incrementAndGet(); }
    }

    public static class Courses implements CourseRepository, IdGenerator {
        private final AtomicLong ids = new AtomicLong();
        private final ConcurrentHashMap<Long, Course> data = new ConcurrentHashMap<>();
        public Course save(Course course) { data.put(course.id(), course); return course; }
        public Optional<Course> findById(Long id) { return Optional.ofNullable(data.get(id)); }
        public boolean existsByCodigo(String codigo) { return data.values().stream().anyMatch(c -> c.codigo().equalsIgnoreCase(codigo)); }
        public Long nextId() { return ids.incrementAndGet(); }
    }
}
