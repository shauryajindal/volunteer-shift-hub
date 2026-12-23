# Volunteer Shift Hub

A Spring Boot REST API for scheduling community volunteers. Organizers publish events and manage rosters. Volunteers find shifts by cause or date, take a place, and see schedule changes in their inbox.

## Local setup

The ready-project ZIP includes a prebuilt JAR in `dist/`. On Windows, double-click `run.bat` to start it with Java 21 or newer. You can also run `java -jar dist/volunteer-shift-hub-1.0.0.jar` from this folder. Source files are committed on the `main` branch in the included local Git repository.

Use Java 21 or newer and Maven 3.9 or newer.

```sh
mvn test
mvn spring-boot:run
```

In IntelliJ IDEA, open this folder as a Maven project, set the Project SDK to Java 21 or newer, and run `VolunteerShiftHubApplication`. Use the project folder as the working directory. The API starts at `http://localhost:8080`.

The default `demo` profile creates a Lakeside Cleanup shift and the following accounts. All five use the password `DemoPass21`.

| Role | Usernames |
| --- | --- |
| Organizer | `mira`, `dev` |
| Volunteer | `asha`, `rohan`, `leena` |

H2 writes the demo database under `data/`. Tests use a separate in-memory database. The application generates a signing key on startup. Set `APP_JWT_SECRET` to a Base64-encoded key of at least 32 bytes to keep existing tokens valid across restarts.

## Try it in Postman

Import [Volunteer Shift Hub.postman_collection.json](postman/Volunteer%20Shift%20Hub.postman_collection.json) and run the collection in order. It uses the seeded accounts, creates a fresh two-place cleanup shift, and saves the access tokens and IDs for later requests. The run covers sign-up, the full-shift response, cancellation by the owning organizer, and the volunteer inbox. Each run creates its own event.

The concurrent last-place case is in `VolunteerShiftHubTest`. Two HTTP requests start from the same barrier against a one-place shift. The test checks for one `201`, one `409`, and exactly one confirmed roster entry.

For a quick login outside Postman, send this body as JSON to `POST /api/auth/login`:

```json
{"username":"mira","password":"DemoPass21"}
```

Copy `accessToken` into the `Authorization: Bearer <token>` header on subsequent requests. Tokens expire in one hour.

## Endpoints

All paths below start with `/api`. Create operations return `201`. All other successful operations return `200`.

| Role | Method | Path | Use |
| --- | --- | --- | --- |
| Any | POST | `/auth/login` | Sign in with `username` and `password` |
| Organizer | POST | `/organizer/events` | Create a draft with `title`, `cause`, `description`, and `location` |
| Organizer | GET | `/organizer/events` | List your events |
| Organizer | POST | `/organizer/events/{id}/publish` | Publish a draft |
| Organizer | POST | `/organizer/events/{id}/shifts` | Add a shift with `name`, `startsAt`, `endsAt`, and `capacity` |
| Organizer | GET | `/organizer/events/{id}/shifts` | View your event's shift history |
| Organizer | GET | `/organizer/shifts/{id}/roster` | View sign-ups, including cancellations |
| Organizer | POST | `/organizer/shifts/{id}/cancel` | Cancel an open shift and notify confirmed volunteers |
| Organizer | POST | `/organizer/shifts/{id}/complete` | Complete a published shift after it ends |
| Volunteer | GET | `/volunteer/shifts?cause=Environment&date=YYYY-MM-DD` | Find upcoming published, open shifts and see remaining places |
| Volunteer | POST | `/volunteer/shifts/{id}/signups` | Claim a place |
| Volunteer | POST | `/volunteer/shifts/{shiftId}/signups/{signupId}/cancel` | Release your place before the shift starts |
| Volunteer | GET | `/volunteer/signups` | View your schedule and sign-up history |
| Volunteer | GET | `/volunteer/notifications` | Read your cancellation notifications |

Use ISO-8601 timestamps such as `2027-08-14T09:00:00Z` for shift times. The optional date filter matches the shift's start date in UTC. Cause matching is case-insensitive. Error responses include `code`, `message`, and a `fields` object for field validation. The API uses `400` for invalid input, `401` for missing or invalid authentication, `403` for the wrong role, `404` for missing or privately owned records, and `409` for state conflicts such as a full shift.

## How sign-ups stay consistent

Sign-up, withdrawal, completion, and cancellation lock the same shift row in their transactions. A sign-up checks the confirmed count while holding that lock. A database constraint also keeps active sign-ups unique per volunteer and shift. Withdrawal releases the place and keeps the original record. Cancelling a shift updates its status, cancels all confirmed sign-ups, and writes their notifications in the same transaction.

## Package and run

```sh
mvn clean verify
java -jar target/volunteer-shift-hub-1.0.0.jar
```

```sh
docker build -t volunteer-shift-hub .
docker run --rm -p 127.0.0.1:8080:8080 -v volunteer-hub-data:/app/data volunteer-shift-hub
```

The GitHub Actions workflow runs `mvn verify` on Java 21. For submission, put this project in your GitHub repository and include the repository URL with the Postman demo.
