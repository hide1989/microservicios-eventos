package co.edu.pascualbravo.enrollment.events;

import org.springframework.context.ApplicationEvent;
import java.time.Instant;

public class EnrollmentCreatedEvent extends ApplicationEvent {

    private final String studentId;
    private final String course;
    private final Instant occurredAt;

    public EnrollmentCreatedEvent(Object source, String studentId, String course) {
        super(source);
        this.studentId  = studentId;
        this.course     = course;
        this.occurredAt = Instant.now();
    }

    public String getStudentId()   { return studentId; }
    public String getCourse()      { return course; }
    public Instant getOccurredAt() { return occurredAt; }
}
