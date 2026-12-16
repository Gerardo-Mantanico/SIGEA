package SIGEC.gt.infrastructure;

import SIGEC.gt.core.application.AcademicService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApplicationConfiguration {
    @Bean
    AcademicService academicService(SIGEC.gt.core.application.port.StudentRepository students,
                                    SIGEC.gt.core.application.port.CourseRepository courses,
                                    SIGEC.gt.core.application.port.AssignmentRepository assignments) {
        return new AcademicService(students, courses, assignments);
    }
}
