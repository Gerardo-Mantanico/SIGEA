package SIGEC.gt.api;

import SIGEC.gt.core.application.AcademicService;
import SIGEC.gt.core.application.AssignCourseCommand;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.Valid;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@Validated
public class AssignCourseEndpoint {
    private final AcademicService service;
    public AssignCourseEndpoint(AcademicService service) { this.service = service; }

    @PostMapping("/api/students/{studentId}/courses")
    @Operation(summary = "Asignar curso a estudiante")
    @ApiResponses({@ApiResponse(responseCode = "204", description = "Curso asignado"),
            @ApiResponse(responseCode = "400", description = "Datos inválidos", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "Estudiante o curso inexistente", content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "409", description = "Curso repetido o sin cupo", content = @Content(schema = @Schema(implementation = ProblemDetail.class)))})
    public ResponseEntity<Void> assign(@PathVariable @NotNull Long studentId, @RequestBody @Valid AssignCourseRequest request) {
        service.assignCourse(new AssignCourseCommand(studentId, request.courseId()));
        return ResponseEntity.noContent().build();
    }

    public record AssignCourseRequest(@NotNull Long courseId) { }
}
