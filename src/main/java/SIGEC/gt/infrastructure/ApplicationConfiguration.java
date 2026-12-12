package SIGEC.gt.infrastructure;

import SIGEC.gt.core.application.AcademicService;
import SIGEC.gt.core.application.port.CourseRepository;
import SIGEC.gt.core.application.port.IdGenerator;
import SIGEC.gt.core.application.port.StudentRepository;
import SIGEC.gt.infrastructure.persistence.InMemoryRepositories;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApplicationConfiguration {
    @Bean(name = {"students", "studentRepository"})
    InMemoryRepositories.Students students() {
        return new InMemoryRepositories.Students();
    }

    @Bean(name = {"courses", "courseRepository"})
    InMemoryRepositories.Courses courses() {
        return new InMemoryRepositories.Courses();
    }

    @Bean
    AcademicService academicService(StudentRepository students, CourseRepository courses,
                                    @Qualifier("students") IdGenerator studentIds,
                                    @Qualifier("courses") IdGenerator courseIds) {
        return new AcademicService(students, courses, studentIds, courseIds);
    }
}
