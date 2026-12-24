package edu.project.volunteer.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "notifications")
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private
    Long id;

    @ManyToOne(optional = false)
    private
    Account recipient;

    @ManyToOne(optional = false)
    private
    Shift shift;

    @Column(nullable = false, length = 350)
    private
    String message;

    @Column(nullable = false)
    private
    Instant createdAt;

    protected Notification() {}

    public Notification(Account recipient, Shift shift, String message, Instant createdAt) {
        this.setRecipient(recipient);
        this.setShift(shift);
        this.setMessage(message);
        this.setCreatedAt(createdAt);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Account getRecipient() {
        return recipient;
    }

    public void setRecipient(Account recipient) {
        this.recipient = recipient;
    }

    public Shift getShift() {
        return shift;
    }

    public void setShift(Shift shift) {
        this.shift = shift;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
