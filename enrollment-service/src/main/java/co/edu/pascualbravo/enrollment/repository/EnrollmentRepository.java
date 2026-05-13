package co.edu.pascualbravo.enrollment.repository;

import co.edu.pascualbravo.enrollment.domain.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {}
