package edu.project.volunteer.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "shifts", indexes = @Index(name = "ix_shift_starts", columnList = "startsAt"))
public class Shift {
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Event getEvent() {
        return event;
    }

    public void setEvent(Event event) {
        this.event = event;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public void setStartsAt(Instant startsAt) {
        this.startsAt = startsAt;
    }

    public Instant getEndsAt() {
        return endsAt;
    }

    public void setEndsAt(Instant endsAt) {
        this.endsAt = endsAt;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public enum Status { OPEN, CANCELLED, COMPLETED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private
    Long id;

    @ManyToOne(optional = false)
    private
    Event event;

    @Column(nullable = false, length = 100)
    private
    String name;

    @Column(nullable = false)
    private
    Instant startsAt;

    @Column(nullable = false)
    private
    Instant endsAt;

    @Column(nullable = false)
    private
    int capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private
    Status status = Status.OPEN;

    protected Shift() {}

    public Shift(Event event, String name, Instant startsAt, Instant endsAt, int capacity) {
        this.setEvent(event);
        this.setName(name);
        this.setStartsAt(startsAt);
        this.setEndsAt(endsAt);
        this.setCapacity(capacity);
    }
}
