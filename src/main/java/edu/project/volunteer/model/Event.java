package edu.project.volunteer.model;

import jakarta.persistence.*;

@Entity
@Table(name = "events")
public class Event {
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Account getOrganizer() {
        return organizer;
    }

    public void setOrganizer(Account organizer) {
        this.organizer = organizer;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCause() {
        return cause;
    }

    public void setCause(String cause) {
        this.cause = cause;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public enum Status { DRAFT, PUBLISHED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private
    Long id;

    @ManyToOne(optional = false)
    private
    Account organizer;

    @Column(nullable = false, length = 120)
    private
    String title;

    @Column(nullable = false, length = 60)
    private
    String cause;

    @Column(nullable = false, length = 1000)
    private
    String description;

    @Column(nullable = false, length = 160)
    private
    String location;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private
    Status status = Status.DRAFT;

    protected Event() {}

    public Event(Account organizer, String title, String cause, String description, String location) {
        this.setOrganizer(organizer);
        this.setTitle(title);
        this.setCause(cause);
        this.setDescription(description);
        this.setLocation(location);
    }
}
