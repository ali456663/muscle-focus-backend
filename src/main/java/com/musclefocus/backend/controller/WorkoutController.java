package com.musclefocus.backend.controller;

import com.musclefocus.backend.model.*;
import com.musclefocus.backend.repository.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.security.Principal;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.List;

@RestController
@RequestMapping("/api/client/workouts")
public class WorkoutController {
    private static final ZoneId SWEDEN = ZoneId.of("Europe/Stockholm");
    private final UserRepository users;
    private final WorkoutRepository workouts;

    public WorkoutController(UserRepository users, WorkoutRepository workouts) {
        this.users = users;
        this.workouts = workouts;
    }

    public record Entry(int week, int day, String splitType, int durationMin, int sets, int kcal) {}
    public record Log(LocalDate today, LocalDate start, long dayOfTrial, Instant nextMidnight, List<Workout> sessions) {}

    private User client(Principal principal) {
        return users.findByEmail(principal.getName()).orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    static long trialDay(LocalDate start, LocalDate today) { return ChronoUnit.DAYS.between(start, today) + 1; }

    private Log log(User client, LocalDate today) {
        LocalDate start = client.getCreatedAt().atZone(ZoneId.systemDefault()).withZoneSameInstant(SWEDEN).toLocalDate();
        return new Log(today, start, trialDay(start, today), today.plusDays(1).atStartOfDay(SWEDEN).toInstant(),
                workouts.findByClientIdOrderByDate(client.getId()));
    }

    @GetMapping
    public Log read(Principal principal) { return log(client(principal), LocalDate.now(SWEDEN)); }

    @PostMapping
    public Log confirm(Principal principal, @RequestBody Entry entry) {
        User client = client(principal);
        LocalDate today = LocalDate.now(SWEDEN);
        Log before = log(client, today);
        if (entry.week() < 1 || entry.week() > 2 || entry.day() < 1 || entry.day() > 7 ||
                (entry.week() - 1) * 7 + entry.day() != before.dayOfTrial())
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        if (entry.splitType() == null || !entry.splitType().matches("[a-z_]{1,32}") || "rest".equals(entry.splitType()) ||
                entry.durationMin() < 1 || entry.durationMin() > 300 || entry.sets() < 0 || entry.sets() > 300 ||
                entry.kcal() < 0 || entry.kcal() > 10000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        if (before.sessions().stream().anyMatch(s -> s.getDate().equals(today))) return before;
        try {
            workouts.saveAndFlush(new Workout(client.getId(), today, entry.week(), entry.day(), entry.splitType(),
                    entry.durationMin(), entry.sets(), entry.kcal()));
        } catch (DataIntegrityViolationException ex) {
            var persisted = log(client, today);
            if (persisted.sessions().stream().noneMatch(s -> s.getDate().equals(today))) throw ex;
            return persisted;
        }
        return log(client, today);
    }
}
