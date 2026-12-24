package edu.project.volunteer;

import edu.project.volunteer.model.*;
import jakarta.validation.constraints.*;
import java.time.Instant;

final class ApiModels {
    private ApiModels() {}

    record Login(@NotBlank @Size(max = 60) String username,
                 @NotBlank @Size(max = 72) String password) {}

    record Token(String accessToken, String tokenType, long expiresIn, Account.Role role) {}

    record NewEvent(@NotBlank @Size(max = 120) String title,
                    @NotBlank @Size(max = 60) String cause,
                    @NotBlank @Size(max = 1000) String description,
                    @NotBlank @Size(max = 160) String location) {}

    record NewShift(@NotBlank @Size(max = 100) String name,
                    @NotNull Instant startsAt,
                    @NotNull Instant endsAt,
                    @Positive int capacity) {}

    record EventView(long id, String title, String cause, String description, String location,
                     Event.Status status) {
        static EventView from(Event event) {
            return new EventView(event.getId(), event.getTitle(), event.getCause(), event.getDescription(),
                    event.getLocation(), event.getStatus());
        }
    }

    record ShiftView(long id, EventView event, String name, Instant startsAt, Instant endsAt,
                     int capacity, long openPlaces, Shift.Status status) {
        static ShiftView from(Shift shift, long taken, Instant now) {
            long openPlaces = 0;
            if (shift.getStatus() == Shift.Status.OPEN && shift.getEvent().getStatus() == Event.Status.PUBLISHED
                    && shift.getStartsAt().isAfter(now)) {
                openPlaces = shift.getCapacity() - taken;
            }
            return new ShiftView(shift.getId(), EventView.from(shift.getEvent()), shift.getName(), shift.getStartsAt(),
                    shift.getEndsAt(), shift.getCapacity(), openPlaces, shift.getStatus());
        }
    }

    record SignupView(long id, long shiftId, long eventId, String eventTitle, String shiftName,
                      String volunteer, String location, Instant startsAt, Instant endsAt,
                      Shift.Status shiftStatus, Signup.Status status, Instant signedUpAt,
                      Instant cancelledAt) {
        static SignupView from(Signup signup) {
            Shift shift = signup.getShift();
            return new SignupView(signup.getId(), shift.getId(), shift.getEvent().getId(), shift.getEvent().getTitle(),
                    shift.getName(), signup.getVolunteer().getUsername(), shift.getEvent().getLocation(), shift.getStartsAt(),
                    shift.getEndsAt(), shift.getStatus(), signup.getStatus(), signup.getSignedUpAt(), signup.getCancelledAt());
        }
    }

    record NotificationView(long id, long shiftId, String message, Instant createdAt) {
        static NotificationView from(Notification notification) {
            return new NotificationView(notification.getId(), notification.getShift().getId(),
                    notification.getMessage(), notification.getCreatedAt());
        }
    }
}
