package edu.project.volunteer;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "signups", uniqueConstraints = @UniqueConstraint(
        name = "uk_shift_active_volunteer", columnNames = {"shift_id", "active_volunteer_id"}),
        indexes = @Index(name = "ix_signup_shift_status", columnList = "shift_id,status"))
class Signup {
    enum Status { CONFIRMED, CANCELLED_BY_VOLUNTEER, CANCELLED_BY_ORGANIZER }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @ManyToOne(optional = false)
    Shift shift;

    @ManyToOne(optional = false)
    Account volunteer;

    @Column(name = "active_volunteer_id")
    Long activeVolunteerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Status status = Status.CONFIRMED;

    @Column(nullable = false)
    Instant signedUpAt;

    Instant cancelledAt;

    protected Signup() {}

    Signup(Shift shift, Account volunteer, Instant signedUpAt) {
        this.shift = shift;
        this.volunteer = volunteer;
        this.activeVolunteerId = volunteer.id;
        this.signedUpAt = signedUpAt;
    }

    void cancel(Status reason, Instant at) {
        status = reason;
        cancelledAt = at;
        activeVolunteerId = null;
    }
}
