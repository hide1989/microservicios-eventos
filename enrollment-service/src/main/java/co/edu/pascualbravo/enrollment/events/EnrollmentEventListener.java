package co.edu.pascualbravo.enrollment.events;

import co.edu.pascualbravo.enrollment.domain.EventRecord;
import co.edu.pascualbravo.enrollment.repository.EventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class EnrollmentEventListener {

    private static final Logger log = LoggerFactory.getLogger(EnrollmentEventListener.class);

    private final EventRepository eventRepository;

    public EnrollmentEventListener(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Async("eventsExecutor")
    @EventListener
    public void onEnrollmentCreated(EnrollmentCreatedEvent event) {
        log.info("EVENTO PUBLICADO: EnrollmentCreated - studentId={} - course={}",
            event.getStudentId(), event.getCourse());

        eventRepository.save(new EventRecord(
            "EnrollmentCreated",
            event.getStudentId(),
            event.getCourse(),
            event.getOccurredAt()
        ));
    }
}
