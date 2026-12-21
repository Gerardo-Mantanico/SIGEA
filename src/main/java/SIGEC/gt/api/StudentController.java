package SIGEC.gt.api;

import SIGEC.gt.core.application.AcademicService;
import SIGEC.gt.core.domain.Course;
import SIGEC.gt.core.domain.Student;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/students")
public class StudentController {
    private final AcademicService service;
    public StudentController(AcademicService service) { this.service = service; }

    @PostMapping
    @Operation(summary = "Registrar estudiante")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Estudiante registrado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "El carné ya existe", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))})
    public ResponseEntity<StudentResponse> create(@Valid @RequestBody StudentRequest request) {
        Student student = service.registerStudent(request.carnet(), request.nombre(), request.correo());
        return ResponseEntity.created(URI.create("/api/students/" + student.id())).body(StudentResponse.from(student));
    }

    @GetMapping("/{id}/courses")
    @Operation(summary = "Consultar cursos del estudiante")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "Cursos del estudiante"),
            @ApiResponse(responseCode = "404", description = "Estudiante inexistente", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))})
    public List<CourseResponse> courses(@PathVariable Long id) {
        return service.coursesForStudent(id).stream().map(CourseResponse::from).toList();
    }

    public record StudentRequest(@NotBlank String carnet, @NotBlank String nombre, @NotBlank @Email String correo) { }
    public record StudentResponse(Long id, String carnet, String nombre, String correo) {
        static StudentResponse from(Student s) { return new StudentResponse(s.id(), s.carnet(), s.nombre(), s.correo()); }
    }
    public record CourseResponse(Long id, String codigo, String nombre, int cupo, int inscritos) {
        static CourseResponse from(Course c) { return new CourseResponse(c.id(), c.codigo(), c.nombre(), c.cupo(), c.enrolled()); }
    }
}
