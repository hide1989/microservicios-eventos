package co.edu.pascualbravo.student.service;

import co.edu.pascualbravo.student.domain.Student;
import co.edu.pascualbravo.student.repository.StudentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class StudentService {

    private final StudentRepository repo;

    public StudentService(StudentRepository repo) {
        this.repo = repo;
    }

    public Student findById(String id) {
        return repo.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                "Estudiante con id=" + id + " no encontrado"));
    }

    public List<Student> findAll() {
        return repo.findAll();
    }
}
