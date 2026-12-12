package SIGEC.gt.api;

import SIGEC.gt.core.application.AcademicService;
import SIGEC.gt.core.domain.Course;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/courses")
public class CourseController {
    private final AcademicService service;
    public CourseController(AcademicService service) { this.service = service; }

    @PostMapping
    @Operation(summary = "Registrar curso")
    @ApiResponses({@ApiResponse(responseCode = "201", description = "Curso registrado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "El código ya existe", content = @Content(schema = @Schema(implementation = ApiError.class)))})
    public ResponseEntity<CourseResponse> create(@Valid @RequestBody CourseRequest request) {
        Course course = service.registerCourse(request.codigo(), request.nombre(), request.cupo());
        return ResponseEntity.created(URI.create("/api/courses/" + course.id())).body(CourseResponse.from(course));
    }

    public record CourseRequest(@NotBlank String codigo, @NotBlank String nombre, @Positive int cupo) { }
    public record CourseResponse(Long id, String codigo, String nombre, int cupo, int inscritos) {
        static CourseResponse from(Course c) { return new CourseResponse(c.id(), c.codigo(), c.nombre(), c.cupo(), c.enrolled()); }
    }
}
