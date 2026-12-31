package com.musclefocus.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.net.URI;
import java.net.http.*;
import java.security.SecureRandom;
import java.time.*;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class TrialEmailVerification {
    private static final Pattern EMAIL = Pattern.compile("^[^\\s@,;<>]+@[^\\s@,;<>]+\\.[^\\s@,;<>]+$");
    private record Challenge(String code, Instant issued, int attempts) {}
    private final Map<String, Challenge> pending = new HashMap<>();
    private final ArrayDeque<Instant> requests = new ArrayDeque<>();
    private final SecureRandom random = new SecureRandom();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5))
            .followRedirects(HttpClient.Redirect.NORMAL).build();
    private final ObjectMapper json;
    private final String url;
    private final String token;

    public TrialEmailVerification(ObjectMapper json, @Value("${trial.mail.url:}") String url,
                                 @Value("${trial.mail.token:}") String token) {
        this.json = json;
        this.url = url;
        this.token = token;
    }

    public String address(String email) {
        String value = email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
        if (value.length() > 254 || !EMAIL.matcher(value).matches())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        return value;
    }

    private synchronized Challenge issue(String email, Instant now) {
        pending.values().removeIf(c -> !c.issued().plusSeconds(900).isAfter(now));
        while (!requests.isEmpty() && !requests.peek().plusSeconds(3600).isAfter(now)) requests.remove();
        Challenge previous = pending.get(email);
        if (requests.size() >= 60 || (previous != null && previous.issued().plusSeconds(60).isAfter(now)))
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS);
        var challenge = new Challenge(String.format(Locale.ROOT, "%08d", random.nextInt(100_000_000)), now, 0);
        pending.put(email, challenge);
        requests.add(now);
        return challenge;
    }

    public void send(String rawEmail) {
        String email = address(rawEmail);
        if (url.isBlank() || token.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
        Challenge challenge = issue(email, Instant.now());
        try {
            var body = json.writeValueAsString(Map.of("type", "trial_verification", "email", email,
                    "code", challenge.code(), "token", token));
            var request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
            var response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200 && json.readTree(response.body()).path("ok").asBoolean()) return;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception ignored) {
            // The relay payload contains the private verification code.
        }
        synchronized (this) { pending.remove(email, challenge); }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE);
    }

    public synchronized boolean consume(String email, String code) {
        var c = pending.get(email);
        if (c == null || !c.issued().plusSeconds(900).isAfter(Instant.now()) || c.attempts() >= 5) return false;
        if (!c.code().equals(code)) {
            pending.put(email, new Challenge(c.code(), c.issued(), c.attempts() + 1));
            return false;
        }
        pending.remove(email);
        return true;
    }
}
