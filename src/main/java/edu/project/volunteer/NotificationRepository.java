package edu.project.volunteer;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

interface NotificationRepository extends JpaRepository<Notification, Long> {
    @EntityGraph(attributePaths = {"recipient", "shift.event.organizer"})
    List<Notification> findByRecipientIdOrderByCreatedAtDescIdDesc(long recipientId);
}
