package co.edu.pascualbravo.student.config;

import co.edu.pascualbravo.student.domain.Student;
import co.edu.pascualbravo.student.domain.StudentStatus;
import co.edu.pascualbravo.student.repository.StudentRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class SeedData {

    @Bean
    CommandLineRunner seedStudents(StudentRepository repo) {
        return args -> repo.saveAll(List.of(
            new Student("1", "Ana Pérez",    StudentStatus.ACTIVE),
            new Student("2", "Juan Gómez",   StudentStatus.INACTIVE),
            new Student("3", "María López",  StudentStatus.ACTIVE),
            new Student("4", "Carlos Ruiz",  StudentStatus.ACTIVE)
        ));
    }
}
