package co.edu.pascualbravo.enrollment.service;

import co.edu.pascualbravo.enrollment.client.StudentClient;
import co.edu.pascualbravo.enrollment.client.StudentDto;
import co.edu.pascualbravo.enrollment.domain.Enrollment;
import co.edu.pascualbravo.enrollment.events.EnrollmentCreatedEvent;
import co.edu.pascualbravo.enrollment.repository.EnrollmentRepository;
import co.edu.pascualbravo.enrollment.web.dto.CreateEnrollmentRequest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepo;
    private final StudentClient studentClient;
    private final ApplicationEventPublisher publisher;

    public EnrollmentService(EnrollmentRepository enrollmentRepo,
                             StudentClient studentClient,
                             ApplicationEventPublisher publisher) {
        this.enrollmentRepo = enrollmentRepo;
        this.studentClient  = studentClient;
        this.publisher      = publisher;
    }

    @Transactional
    public Enrollment create(CreateEnrollmentRequest request) {
        StudentDto student = studentClient.findById(request.studentId())
            .orElseThrow(() -> new IllegalArgumentException(
                "El estudiante con id=" + request.studentId() + " no existe"));

        if (!"ACTIVE".equals(student.status())) {
            throw new IllegalArgumentException(
                "El estudiante con id=" + request.studentId() + " no está activo");
        }

        Enrollment saved = enrollmentRepo.save(
            new Enrollment(request.studentId(), request.course(), Instant.now()));

        publisher.publishEvent(new EnrollmentCreatedEvent(this, saved.getStudentId(), saved.getCourse()));

        return saved;
    }

    public List<Enrollment> findAll() {
        return enrollmentRepo.findAll();
    }
}
