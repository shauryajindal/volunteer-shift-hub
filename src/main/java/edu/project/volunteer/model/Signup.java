package edu.project.volunteer.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "signups", uniqueConstraints = @UniqueConstraint(
        name = "uk_shift_active_volunteer", columnNames = {"shift_id", "active_volunteer_id"}),
        indexes = @Index(name = "ix_signup_shift_status", columnList = "shift_id,status"))
public class Signup {
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Shift getShift() {
        return shift;
    }

    public void setShift(Shift shift) {
        this.shift = shift;
    }

    public Account getVolunteer() {
        return volunteer;
    }

    public void setVolunteer(Account volunteer) {
        this.volunteer = volunteer;
    }

    public Long getActiveVolunteerId() {
        return activeVolunteerId;
    }

    public void setActiveVolunteerId(Long activeVolunteerId) {
        this.activeVolunteerId = activeVolunteerId;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public Instant getSignedUpAt() {
        return signedUpAt;
    }

    public void setSignedUpAt(Instant signedUpAt) {
        this.signedUpAt = signedUpAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public void setCancelledAt(Instant cancelledAt) {
        this.cancelledAt = cancelledAt;
    }

    public enum Status { CONFIRMED, CANCELLED_BY_VOLUNTEER, CANCELLED_BY_ORGANIZER }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private
    Long id;

    @ManyToOne(optional = false)
    private
    Shift shift;

    @ManyToOne(optional = false)
    private
    Account volunteer;

    @Column(name = "active_volunteer_id")
    private
    Long activeVolunteerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private
    Status status = Status.CONFIRMED;

    @Column(nullable = false)
    private
    Instant signedUpAt;

    private Instant cancelledAt;

    protected Signup() {}

    public Signup(Shift shift, Account volunteer, Instant signedUpAt) {
        this.setShift(shift);
        this.setVolunteer(volunteer);
        this.setActiveVolunteerId(volunteer.getId());
        this.setSignedUpAt(signedUpAt);
    }

    public void cancel(Status reason, Instant at) {
        setStatus(reason);
        setCancelledAt(at);
        setActiveVolunteerId(null);
    }
}
