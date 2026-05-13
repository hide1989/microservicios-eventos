package co.edu.pascualbravo.enrollment.web.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateEnrollmentRequest(
    @NotBlank(message = "studentId es requerido") String studentId,
    @NotBlank(message = "course es requerido")    String course
) {}
