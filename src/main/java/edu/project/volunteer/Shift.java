package edu.project.volunteer;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "shifts", indexes = @Index(name = "ix_shift_starts", columnList = "startsAt"))
public class Shift {
    enum Status { OPEN, CANCELLED, COMPLETED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(optional = false)
    Event event;

    @Column(nullable = false, length = 100)
    String name;

    @Column(nullable = false)
    Instant startsAt;

    @Column(nullable = false)
    Instant endsAt;

    @Column(nullable = false)
    int capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Status status = Status.OPEN;

    protected Shift() {}

    Shift(Event event, String name, Instant startsAt, Instant endsAt, int capacity) {
        this.event = event;
        this.name = name;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.capacity = capacity;
    }
}
