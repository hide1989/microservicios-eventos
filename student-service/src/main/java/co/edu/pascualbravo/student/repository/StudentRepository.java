package co.edu.pascualbravo.student.repository;

import co.edu.pascualbravo.student.domain.Student;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentRepository extends JpaRepository<Student, String> {}
