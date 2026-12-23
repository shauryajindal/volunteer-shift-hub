package edu.project.volunteer;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notifications")
class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(optional = false)
    Account recipient;

    @ManyToOne(optional = false)
    Shift shift;

    @Column(nullable = false, length = 350)
    String message;

    @Column(nullable = false)
    Instant createdAt;

    protected Notification() {}

    Notification(Account recipient, Shift shift, String message, Instant createdAt) {
        this.recipient = recipient;
        this.shift = shift;
        this.message = message;
        this.createdAt = createdAt;
    }
}
