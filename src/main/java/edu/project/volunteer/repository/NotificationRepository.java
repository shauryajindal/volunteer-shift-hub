package edu.project.volunteer.repository;

import java.util.List;

import edu.project.volunteer.model.Notification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    @EntityGraph(attributePaths = {"recipient", "shift.event.organizer"})
    List<Notification> findByRecipientIdOrderByCreatedAtDescIdDesc(long recipientId);
}
