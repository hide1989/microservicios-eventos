package co.edu.pascualbravo.student.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "students")
public class Student {

    @Id
    private String id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StudentStatus status;

    public Student() {}

    public Student(String id, String name, StudentStatus status) {
        this.id = id;
        this.name = name;
        this.status = status;
    }

    public String getId()           { return id; }
    public String getName()         { return name; }
    public StudentStatus getStatus(){ return status; }
}
