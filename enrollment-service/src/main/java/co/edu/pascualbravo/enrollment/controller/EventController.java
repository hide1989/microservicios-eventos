package co.edu.pascualbravo.enrollment.controller;

import co.edu.pascualbravo.enrollment.domain.EventRecord;
import co.edu.pascualbravo.enrollment.repository.EventRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/events")
public class EventController {

    private final EventRepository eventRepository;

    public EventController(EventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @GetMapping
    public ResponseEntity<List<EventRecord>> getAll() {
        return ResponseEntity.ok(eventRepository.findAllByOrderByOccurredAtDesc());
    }
}
