package edu.project.volunteer;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

interface EventRepository extends JpaRepository<Event, Long> {
    List<Event> findByOrganizerIdOrderByIdDesc(long organizerId);
}
