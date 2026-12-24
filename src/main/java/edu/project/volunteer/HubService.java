package edu.project.volunteer;

import static edu.project.volunteer.ApiModels.*;
import static edu.project.volunteer.ApiErrors.Problem;
import static edu.project.volunteer.model.Signup.Status.*;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;

import edu.project.volunteer.model.*;
import edu.project.volunteer.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class HubService {
    private final AccountRepository accounts;
    private final EventRepository events;
    private final ShiftRepository shifts;
    private final SignupRepository signups;
    private final NotificationRepository notifications;
    private final Clock clock;

    HubService(AccountRepository accounts, EventRepository events, ShiftRepository shifts,
               SignupRepository signups, NotificationRepository notifications, Clock clock) {
        this.accounts = accounts;
        this.events = events;
        this.shifts = shifts;
        this.signups = signups;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional
    EventView createEvent(long organizerId, NewEvent input) {
        Account organizer = account(organizerId);
        Event event = new Event(organizer, input.title().strip(), input.cause().strip(),
                input.description().strip(), input.location().strip());
        return EventView.from(events.save(event));
    }

    List<EventView> myEvents(long organizerId) {
        return events.findByOrganizerIdOrderByIdDesc(organizerId).stream().map(EventView::from).toList();
    }

    @Transactional
    EventView publish(long organizerId, long eventId) {
        Event event = ownedEvent(organizerId, eventId);
        event.setStatus(Event.Status.PUBLISHED);
        return EventView.from(event);
    }

    @Transactional
    ShiftView addShift(long organizerId, long eventId, NewShift input) {
        Event event = ownedEvent(organizerId, eventId);
        Instant now = clock.instant();
        if (!input.startsAt().isAfter(now) || !input.endsAt().isAfter(input.startsAt())) {
            throw Problem.invalid("A shift must start in the future and end after it starts.");
        }
        Shift shift = new Shift(event, input.name().strip(), input.startsAt(), input.endsAt(), input.capacity());
        return ShiftView.from(shifts.save(shift), 0, now);
    }

    List<ShiftView> eventShifts(long organizerId, long eventId) {
        ownedEvent(organizerId, eventId);
        return availability(shifts.findSchedule(eventId), clock.instant());
    }

    List<ShiftView> discover(LocalDate date, String cause) {
        Instant from = Instant.EPOCH;
        Instant to = Instant.parse("9999-12-31T00:00:00Z");
        if (date != null) {
            if (date.getYear() < 1970 || date.getYear() > 9998) {
                throw Problem.invalid("Use a date between 1970 and 9998.");
            }
            from = date.atStartOfDay().toInstant(ZoneOffset.UTC);
            to = date.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        }
        String filter = cause == null ? "" : cause.strip().toLowerCase(Locale.ROOT);
        Instant now = clock.instant();
        return availability(shifts.discover(now, from, to, filter), now);
    }

    @Transactional
    SignupView signUp(long volunteerId, long shiftId) {
        Shift shift = lockedShift(shiftId);
        if (shift.getEvent().getStatus() != Event.Status.PUBLISHED) {
            throw Problem.missing("Shift");
        }
        Instant now = clock.instant();
        if (shift.getStatus() != Shift.Status.OPEN || !shift.getStartsAt().isAfter(now)) {
            throw Problem.conflict("shift_closed", "This shift is closed for sign-ups.");
        }
        if (signups.existsByShiftIdAndActiveVolunteerId(shiftId, volunteerId)) {
            throw Problem.conflict("already_signed_up", "You already have a place on this shift.");
        }
        if (signups.countByShiftIdAndStatus(shiftId, CONFIRMED) >= shift.getCapacity()) {
            throw Problem.conflict("shift_full", "All places on this shift have been claimed.");
        }
        return SignupView.from(signups.save(new Signup(shift, account(volunteerId), now)));
    }

    @Transactional
    SignupView withdraw(long volunteerId, long shiftId, long signupId) {
        Shift shift = lockedShift(shiftId);
        Signup signup = signups.findByIdAndShiftIdAndVolunteerId(signupId, shiftId, volunteerId)
                .orElseThrow(() -> Problem.missing("Sign-up"));
        if (signup.getStatus() == CANCELLED_BY_VOLUNTEER) {
            return SignupView.from(signup);
        }
        Instant now = clock.instant();
        if (signup.getStatus() != CONFIRMED || shift.getStatus() != Shift.Status.OPEN || !shift.getStartsAt().isAfter(now)) {
            throw Problem.conflict("signup_closed", "This sign-up can no longer be withdrawn.");
        }
        signup.cancel(CANCELLED_BY_VOLUNTEER, now);
        return SignupView.from(signup);
    }

    List<SignupView> mySignups(long volunteerId) {
        return signups.findByVolunteerIdOrderBySignedUpAtDescIdDesc(volunteerId).stream()
                .map(SignupView::from).toList();
    }

    List<SignupView> roster(long organizerId, long shiftId) {
        Shift shift = shifts.findById(shiftId).orElseThrow(() -> Problem.missing("Shift"));
        checkShiftOwner(organizerId, shift);
        return signups.findByShiftIdOrderBySignedUpAtAscIdAsc(shiftId).stream().map(SignupView::from).toList();
    }

    @Transactional
    ShiftView cancelShift(long organizerId, long shiftId) {
        Shift shift = lockedShift(shiftId);
        checkShiftOwner(organizerId, shift);
        Instant now = clock.instant();
        if (shift.getStatus() == Shift.Status.CANCELLED) {
            return ShiftView.from(shift, 0, now);
        }
        if (shift.getStatus() != Shift.Status.OPEN) {
            throw Problem.conflict("shift_closed", "Only an open shift can be cancelled.");
        }

        shift.setStatus(Shift.Status.CANCELLED);
        String message = shift.getEvent().getTitle() + " / " + shift.getName() + " has been cancelled.";
        List<Signup> confirmed = signups.findByShiftIdAndStatus(shiftId, CONFIRMED);
        for (Signup signup : confirmed) {
            signup.cancel(CANCELLED_BY_ORGANIZER, now);
            notifications.save(new Notification(signup.getVolunteer(), shift, message, now));
        }
        return ShiftView.from(shift, 0, now);
    }

    @Transactional
    ShiftView completeShift(long organizerId, long shiftId) {
        Shift shift = lockedShift(shiftId);
        checkShiftOwner(organizerId, shift);
        Instant now = clock.instant();
        if (shift.getStatus() == Shift.Status.COMPLETED) {
            return ShiftView.from(shift, 0, now);
        }
        if (shift.getStatus() != Shift.Status.OPEN || shift.getEvent().getStatus() != Event.Status.PUBLISHED
                || now.isBefore(shift.getEndsAt())) {
            throw Problem.conflict("shift_not_complete", "An open, published shift can be completed after it ends.");
        }
        shift.setStatus(Shift.Status.COMPLETED);
        return ShiftView.from(shift, 0, now);
    }

    List<NotificationView> inbox(long volunteerId) {
        return notifications.findByRecipientIdOrderByCreatedAtDescIdDesc(volunteerId).stream()
                .map(NotificationView::from).toList();
    }

    private List<ShiftView> availability(List<ShiftRepository.Availability> rows, Instant now) {
        return rows.stream().map(row -> ShiftView.from(row.getShift(), row.getTaken(), now)).toList();
    }

    private Account account(long id) {
        return accounts.findById(id).orElseThrow(() -> Problem.missing("Account"));
    }

    private Event ownedEvent(long organizerId, long eventId) {
        return events.findById(eventId).filter(event -> event.getOrganizer().getId() == organizerId)
                .orElseThrow(() -> Problem.missing("Event"));
    }

    private Shift lockedShift(long shiftId) {
        return shifts.lockById(shiftId).orElseThrow(() -> Problem.missing("Shift"));
    }

    private void checkShiftOwner(long organizerId, Shift shift) {
        if (shift.getEvent().getOrganizer().getId() != organizerId) {
            throw Problem.missing("Shift");
        }
    }
}
