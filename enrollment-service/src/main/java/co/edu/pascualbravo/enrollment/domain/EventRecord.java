package co.edu.pascualbravo.enrollment.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "event_records")
public class EventRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String studentId;

    @Column(nullable = false)
    private String course;

    @Column(nullable = false)
    private Instant occurredAt;

    public EventRecord() {}

    public EventRecord(String type, String studentId, String course, Instant occurredAt) {
        this.type       = type;
        this.studentId  = studentId;
        this.course     = course;
        this.occurredAt = occurredAt;
    }

    public Long getId()          { return id; }
    public String getType()      { return type; }
    public String getStudentId() { return studentId; }
    public String getCourse()    { return course; }
    public Instant getOccurredAt(){ return occurredAt; }
}
