package co.edu.pascualbravo.enrollment.repository;

import co.edu.pascualbravo.enrollment.domain.EventRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventRepository extends JpaRepository<EventRecord, Long> {
    List<EventRecord> findAllByOrderByOccurredAtDesc();
}
