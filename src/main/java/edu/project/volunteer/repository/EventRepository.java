package edu.project.volunteer.repository;

import java.util.List;

import edu.project.volunteer.model.Event;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findByOrganizerIdOrderByIdDesc(long organizerId);
}
