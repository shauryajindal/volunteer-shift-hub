package edu.project.volunteer;

import static edu.project.volunteer.ApiModels.*;

import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class HubController {
    private final HubService hub;

    HubController(HubService hub) {
        this.hub = hub;
    }

    @PostMapping("/organizer/events")
    @ResponseStatus(HttpStatus.CREATED)
    EventView createEvent(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NewEvent input) {
        return hub.createEvent(accountId(jwt), input);
    }

    @GetMapping("/organizer/events")
    List<EventView> myEvents(@AuthenticationPrincipal Jwt jwt) {
        return hub.myEvents(accountId(jwt));
    }

    @PostMapping("/organizer/events/{id}/publish")
    EventView publish(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return hub.publish(accountId(jwt), id);
    }

    @PostMapping("/organizer/events/{id}/shifts")
    @ResponseStatus(HttpStatus.CREATED)
    ShiftView addShift(@AuthenticationPrincipal Jwt jwt, @PathVariable long id,
                       @Valid @RequestBody NewShift input) {
        return hub.addShift(accountId(jwt), id, input);
    }

    @GetMapping("/organizer/events/{id}/shifts")
    List<ShiftView> eventShifts(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return hub.eventShifts(accountId(jwt), id);
    }

    @GetMapping("/organizer/shifts/{id}/roster")
    List<SignupView> roster(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return hub.roster(accountId(jwt), id);
    }

    @PostMapping("/organizer/shifts/{id}/cancel")
    ShiftView cancelShift(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return hub.cancelShift(accountId(jwt), id);
    }

    @PostMapping("/organizer/shifts/{id}/complete")
    ShiftView completeShift(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return hub.completeShift(accountId(jwt), id);
    }

    @GetMapping("/volunteer/shifts")
    List<ShiftView> discover(@RequestParam(required = false) String cause,
                             @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                             LocalDate date) {
        return hub.discover(date, cause);
    }

    @PostMapping("/volunteer/shifts/{id}/signups")
    @ResponseStatus(HttpStatus.CREATED)
    SignupView signUp(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        return hub.signUp(accountId(jwt), id);
    }

    @PostMapping("/volunteer/shifts/{shiftId}/signups/{signupId}/cancel")
    SignupView withdraw(@AuthenticationPrincipal Jwt jwt, @PathVariable long shiftId,
                        @PathVariable long signupId) {
        return hub.withdraw(accountId(jwt), shiftId, signupId);
    }

    @GetMapping("/volunteer/signups")
    List<SignupView> mySignups(@AuthenticationPrincipal Jwt jwt) {
        return hub.mySignups(accountId(jwt));
    }

    @GetMapping("/volunteer/notifications")
    List<NotificationView> inbox(@AuthenticationPrincipal Jwt jwt) {
        return hub.inbox(accountId(jwt));
    }

    private long accountId(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }
}
