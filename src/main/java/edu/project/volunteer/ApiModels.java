package edu.project.volunteer;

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
            return new EventView(event.id, event.title, event.cause, event.description,
                    event.location, event.status);
        }
    }

    record ShiftView(long id, EventView event, String name, Instant startsAt, Instant endsAt,
                     int capacity, long openPlaces, Shift.Status status) {
        static ShiftView from(Shift shift, long taken, Instant now) {
            long openPlaces = 0;
            if (shift.status == Shift.Status.OPEN && shift.event.status == Event.Status.PUBLISHED
                    && shift.startsAt.isAfter(now)) {
                openPlaces = shift.capacity - taken;
            }
            return new ShiftView(shift.id, EventView.from(shift.event), shift.name, shift.startsAt,
                    shift.endsAt, shift.capacity, openPlaces, shift.status);
        }
    }

    record SignupView(long id, long shiftId, long eventId, String eventTitle, String shiftName,
                      String volunteer, String location, Instant startsAt, Instant endsAt,
                      Shift.Status shiftStatus, Signup.Status status, Instant signedUpAt,
                      Instant cancelledAt) {
        static SignupView from(Signup signup) {
            Shift shift = signup.shift;
            return new SignupView(signup.id, shift.id, shift.event.id, shift.event.title,
                    shift.name, signup.volunteer.username, shift.event.location, shift.startsAt,
                    shift.endsAt, shift.status, signup.status, signup.signedUpAt, signup.cancelledAt);
        }
    }

    record NotificationView(long id, long shiftId, String message, Instant createdAt) {
        static NotificationView from(Notification notification) {
            return new NotificationView(notification.id, notification.shift.id,
                    notification.message, notification.createdAt);
        }
    }
}
