package edu.project.volunteer;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import edu.project.volunteer.model.Account;
import edu.project.volunteer.model.Event;
import edu.project.volunteer.model.Shift;
import edu.project.volunteer.repository.AccountRepository;
import edu.project.volunteer.repository.EventRepository;
import edu.project.volunteer.repository.ShiftRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
class DemoData implements ApplicationRunner {
    private final AccountRepository accounts;
    private final EventRepository events;
    private final ShiftRepository shifts;
    private final PasswordEncoder passwords;
    private final Clock clock;

    DemoData(AccountRepository accounts, EventRepository events, ShiftRepository shifts,
             PasswordEncoder passwords, Clock clock) {
        this.accounts = accounts;
        this.events = events;
        this.shifts = shifts;
        this.passwords = passwords;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        Account mira = addAccount("mira", Account.Role.ORGANIZER);
        addAccount("dev", Account.Role.ORGANIZER);
        addAccount("asha", Account.Role.VOLUNTEER);
        addAccount("rohan", Account.Role.VOLUNTEER);
        addAccount("leena", Account.Role.VOLUNTEER);

        if (events.count() == 0) {
            Event cleanup = new Event(mira, "Lakeside Cleanup", "Environment",
                    "Help collect litter along the walking path. Gloves and bags are provided.",
                    "Lakeview Park, east gate");
            cleanup.setStatus(Event.Status.PUBLISHED);
            events.save(cleanup);
            Instant start = clock.instant().plus(7, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);
            shifts.save(new Shift(cleanup, "East trail team", start, start.plus(2, ChronoUnit.HOURS), 2));
        }
    }

    private Account addAccount(String username, Account.Role role) {
        return accounts.findByUsername(username)
                .orElseGet(() -> accounts.save(new Account(username, passwords.encode("DemoPass21"), role)));
    }
}
