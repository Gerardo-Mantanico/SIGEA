package SIGEC.gt.core.domain;

import java.time.Instant;

public record AssignedStudent(Long id, String carnet, String nombre, String correo, Instant assignedAt) { }
