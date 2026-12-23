package edu.project.volunteer;

import jakarta.persistence.*;

@Entity
@Table(name = "events")
class Event {
    enum Status { DRAFT, PUBLISHED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(optional = false)
    Account organizer;

    @Column(nullable = false, length = 120)
    String title;

    @Column(nullable = false, length = 60)
    String cause;

    @Column(nullable = false, length = 1000)
    String description;

    @Column(nullable = false, length = 160)
    String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Status status = Status.DRAFT;

    protected Event() {}

    Event(Account organizer, String title, String cause, String description, String location) {
        this.organizer = organizer;
        this.title = title;
        this.cause = cause;
        this.description = description;
        this.location = location;
    }
}
