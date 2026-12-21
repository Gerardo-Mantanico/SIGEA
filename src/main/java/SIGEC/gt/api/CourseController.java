package SIGEC.gt.api;

import SIGEC.gt.core.application.AcademicService;
import SIGEC.gt.core.domain.Course;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/courses")
public class CourseController {
    private final AcademicService service;
    public CourseController(AcademicService service) { this.service = service; }

    @PostMapping
    @Operation(summary = "Registrar curso")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Curso registrado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "El código ya existe", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))})
    public ResponseEntity<CourseResponse> create(@Valid @RequestBody CourseRequest request) {
        Course course = service.registerCourse(request.codigo(), request.nombre(), request.cupo());
        return ResponseEntity.created(URI.create("/api/courses/" + course.id())).body(CourseResponse.from(course));
    }

    @GetMapping("/{code}/students")
    @Operation(summary = "Consultar estudiantes asignados a un curso")
    public List<AssignedStudentResponse> students(
            @PathVariable String code,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return service.studentsForCourse(code, from, to).stream()
                .map(assigned -> new AssignedStudentResponse(assigned.id(), assigned.carnet(), assigned.nombre(),
                        assigned.correo(), assigned.assignedAt()))
                .toList();
    }

    public record CourseRequest(@NotBlank String codigo, @NotBlank String nombre, @Positive int cupo) { }
    public record CourseResponse(Long id, String codigo, String nombre, int cupo, int inscritos) {
        static CourseResponse from(Course c) { return new CourseResponse(c.id(), c.codigo(), c.nombre(), c.cupo(), c.enrolled()); }
    }

    public record AssignedStudentResponse(Long id, String carnet, String nombre, String correo, Instant assignedAt) { }
}
