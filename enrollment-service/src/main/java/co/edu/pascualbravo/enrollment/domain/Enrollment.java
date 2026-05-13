package co.edu.pascualbravo.enrollment.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "enrollments")
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String studentId;

    @Column(nullable = false)
    private String course;

    @Column(nullable = false)
    private Instant createdAt;

    public Enrollment() {}

    public Enrollment(String studentId, String course, Instant createdAt) {
        this.studentId = studentId;
        this.course    = course;
        this.createdAt = createdAt;
    }

    public Long getId()        { return id; }
    public String getStudentId(){ return studentId; }
    public String getCourse()  { return course; }
    public Instant getCreatedAt(){ return createdAt; }
}
