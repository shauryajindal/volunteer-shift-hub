package edu.project.volunteer;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import edu.project.volunteer.model.Event;
import edu.project.volunteer.model.Shift;
import edu.project.volunteer.repository.EventRepository;
import edu.project.volunteer.repository.ShiftRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:volunteer-tests;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class VolunteerShiftHubTest {
    private final HttpClient client = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();

    @LocalServerPort
    int port;

    @Autowired
    EventRepository events;

    @Autowired
    ShiftRepository shifts;

    private String organizer;
    private String otherOrganizer;
    private String asha;
    private String rohan;
    private String leena;

    @BeforeAll
    void logIn() throws Exception {
        organizer = login("mira");
        otherOrganizer = login("dev");
        asha = login("asha");
        rohan = login("rohan");
        leena = login("leena");
    }

    @Test
    void publishesShiftAndNotifiesOnlyConfirmedVolunteersOnCancellation() throws Exception {
        long event = createEvent("Riverbank Sweep", "Conservation");
        Instant start = Instant.now().plus(3, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        long shift = createShift(event, start, 2);

        String filter = "/api/volunteer/shifts?cause=conservation&date=" + start.toString().substring(0, 10);
        assertThat(get(filter, asha).checked(200)).isEmpty();
        assertThat(post(signups(shift), asha).status()).isEqualTo(404);
        publish(event);
        JsonNode results = get(filter, asha).checked(200);
        assertThat(results).hasSize(1);
        assertThat(results.get(0).path("openPlaces").asInt()).isEqualTo(2);

        long first = post(signups(shift), asha).checked(201).path("id").asLong();
        long second = post(signups(shift), rohan).checked(201).path("id").asLong();
        assertThat(post(signups(shift) + "/" + second + "/cancel", leena).status()).isEqualTo(404);
        assertThat(post(signups(shift) + "/" + second + "/cancel", rohan)
                .checked(200).path("status").asText()).isEqualTo("CANCELLED_BY_VOLUNTEER");
        assertThat(get(filter, asha).checked(200).get(0).path("openPlaces").asInt()).isEqualTo(1);
        assertThat(post(signups(shift), rohan).checked(201).path("id").asLong()).isNotEqualTo(second);
        assertThat(post(signups(shift), leena).checked(409).path("code").asText()).isEqualTo("shift_full");

        assertThat(get("/api/volunteer/signups", asha).checked(200).valueStream()
                .filter(node -> node.path("id").asLong() == first)
                .map(node -> node.path("status").asText()).toList()).containsExactly("CONFIRMED");

        String cancel = "/api/organizer/shifts/" + shift + "/cancel";
        assertThat(post(cancel, otherOrganizer).status()).isEqualTo(404);
        assertThat(post(cancel, organizer).checked(200).path("status").asText()).isEqualTo("CANCELLED");
        post(cancel, organizer).checked(200);
        assertThat(post(signups(shift), leena).checked(409).path("code").asText()).isEqualTo("shift_closed");
        assertThat(get(filter, asha).checked(200)).isEmpty();

        JsonNode roster = get("/api/organizer/shifts/" + shift + "/roster", organizer).checked(200);
        assertThat(roster.valueStream().map(item -> item.path("status").asText()).toList())
                .containsExactly("CANCELLED_BY_ORGANIZER", "CANCELLED_BY_VOLUNTEER", "CANCELLED_BY_ORGANIZER");
        assertThat(notifications(asha, shift)).hasSize(1);
        assertThat(notifications(rohan, shift)).hasSize(1);
        assertThat(notifications(leena, shift)).isEmpty();
        assertThat(get("/api/volunteer/signups", asha).checked(200).valueStream()
                .filter(node -> node.path("id").asLong() == first)
                .map(node -> node.path("shiftStatus").asText()).toList()).containsExactly("CANCELLED");
    }

    @Test
    void twoVolunteersRaceForTheLastPlace() throws Exception {
        long event = createEvent("Book Sort", "Literacy");
        long shift = createShift(event, Instant.now().plus(4, ChronoUnit.DAYS), 1);
        publish(event);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try (var workers = Executors.newFixedThreadPool(2)) {
            var first = workers.submit(() -> raceSignup(ready, start, shift, asha));
            var second = workers.submit(() -> raceSignup(ready, start, shift, rohan));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            List<Reply> replies = List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
            assertThat(replies.stream().map(Reply::status).toList()).containsExactlyInAnyOrder(201, 409);
            assertThat(replies.stream().filter(reply -> reply.status() == 409)
                    .map(reply -> reply.body().path("code").asText()).toList()).containsExactly("shift_full");
        }
        JsonNode roster = get("/api/organizer/shifts/" + shift + "/roster", organizer).checked(200);
        assertThat(roster).hasSize(1);
        assertThat(roster.get(0).path("status").asText()).isEqualTo("CONFIRMED");
        assertThat(get("/api/organizer/shifts/" + shift + "/roster", otherOrganizer).status()).isEqualTo(404);
    }

    @Test
    void sameVolunteerCannotHoldTwoPlacesOnAShift() throws Exception {
        long event = createEvent("Seed Exchange", "Gardening");
        long shift = createShift(event, Instant.now().plus(5, ChronoUnit.DAYS), 3);
        publish(event);
        post(signups(shift), leena).checked(201);
        assertThat(post(signups(shift), leena).checked(409).path("code").asText())
                .isEqualTo("already_signed_up");
        assertThat(post(signups(shift), asha).status()).isEqualTo(201);
    }

    @Test
    void validatesInputAndChecksRoleAndAuthentication() throws Exception {
        assertThat(get("/api/volunteer/shifts", null).checked(401).path("code").asText())
                .isEqualTo("unauthorized");
        assertThat(get("/api/volunteer/shifts", "invalid-token").status()).isEqualTo(401);
        assertThat(get("/api/organizer/events", asha).checked(403).path("code").asText())
                .isEqualTo("forbidden");
        assertThat(send("POST", "/api/auth/login", null, """
                {"username":"mira","password":"wrong"}
                """).checked(401).path("code").asText()).isEqualTo("invalid_login");

        long event = createEvent("Meal Packing", "Food");
        Instant start = Instant.now().plus(6, ChronoUnit.DAYS);
        String path = "/api/organizer/events/" + event + "/shifts";
        assertThat(send("POST", path, organizer, shiftBody(start, start.plusSeconds(60), 0))
                .checked(400).path("fields").has("capacity")).isTrue();
        assertThat(send("POST", path, organizer, shiftBody(start, start.minusSeconds(60), 1))
                .checked(400).path("code").asText()).isEqualTo("invalid_request");
        assertThat(get("/api/volunteer/shifts?date=tomorrow", asha).status()).isEqualTo(400);
    }

    @Test
    void completesOnlyAfterThePublishedShiftEnds() throws Exception {
        long eventId = createEvent("Donation Table", "Food");
        long upcoming = createShift(eventId, Instant.now().plus(2, ChronoUnit.DAYS), 2);
        publish(eventId);
        assertThat(post("/api/organizer/shifts/" + upcoming + "/complete", organizer).status()).isEqualTo(409);

        Event event = events.findById(eventId).orElseThrow();
        Instant now = Instant.now();
        Shift past = shifts.save(new Shift(event, "Morning table", now.minusSeconds(7200),
                now.minusSeconds(3600), 2));
        assertThat(post(signups(past.getId()), asha).checked(409).path("code").asText()).isEqualTo("shift_closed");
        assertThat(post("/api/organizer/shifts/" + past.getId() + "/complete", organizer)
                .checked(200).path("status").asText()).isEqualTo("COMPLETED");
        assertThat(post("/api/organizer/shifts/" + past.getId() + "/cancel", organizer).status()).isEqualTo(409);
    }

    private Reply raceSignup(CountDownLatch ready, CountDownLatch start, long shift, String token) throws Exception {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("The two requests did not reach the starting barrier.");
        }
        return post(signups(shift), token);
    }

    private List<JsonNode> notifications(String token, long shift) throws Exception {
        return get("/api/volunteer/notifications", token).checked(200).valueStream()
                .filter(node -> node.path("shiftId").asLong() == shift).toList();
    }

    private long createEvent(String title, String cause) throws Exception {
        return send("POST", "/api/organizer/events", organizer, """
                {"title":"%s","cause":"%s","description":"Meet at the entrance.","location":"Community hall"}
                """.formatted(title, cause)).checked(201).path("id").asLong();
    }

    private long createShift(long event, Instant start, int capacity) throws Exception {
        return send("POST", "/api/organizer/events/" + event + "/shifts", organizer,
                shiftBody(start, start.plus(2, ChronoUnit.HOURS), capacity)).checked(201).path("id").asLong();
    }

    private String shiftBody(Instant start, Instant end, int capacity) {
        return """
                {"name":"Morning team","startsAt":"%s","endsAt":"%s","capacity":%d}
                """.formatted(start, end, capacity);
    }

    private void publish(long event) throws Exception {
        assertThat(post("/api/organizer/events/" + event + "/publish", organizer)
                .checked(200).path("status").asText()).isEqualTo("PUBLISHED");
    }

    private String login(String user) throws Exception {
        return send("POST", "/api/auth/login", null, """
                {"username":"%s","password":"DemoPass21"}
                """.formatted(user)).checked(200).path("accessToken").asText();
    }

    private String signups(long shift) {
        return "/api/volunteer/shifts/" + shift + "/signups";
    }

    private Reply get(String path, String token) throws Exception {
        return send("GET", path, token, null);
    }

    private Reply post(String path, String token) throws Exception {
        return send("POST", path, token, null);
    }

    private Reply send(String method, String path, String token, String body) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(10));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            request.header("Content-Type", "application/json");
        }
        request.method(method, body == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(body));
        HttpResponse<String> response = client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        return new Reply(response.statusCode(), json.readTree(response.body()));
    }

    private record Reply(int status, JsonNode body) {
        JsonNode checked(int expected) {
            assertThat(status).as("Response body: %s", body).isEqualTo(expected);
            return body;
        }
    }
}
