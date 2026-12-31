package com.musclefocus.backend.controller;

import com.musclefocus.backend.model.*;
import com.musclefocus.backend.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

class WorkoutControllerTest {
    @Test
    void todayCountsOnceAndTomorrowOnlyOpensOnItsDate() {
        var users = mock(UserRepository.class);
        var workouts = mock(WorkoutRepository.class);
        var entries = new ArrayList<Workout>();
        var client = User.builder().id(1L).email("client@example.test").build();
        var today = LocalDate.now(ZoneId.of("Europe/Stockholm"));
        var start = today.atTime(12, 0).atZone(ZoneId.of("Europe/Stockholm")).withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();
        client.setCreatedAt(start);
        when(users.findByEmail(client.getEmail())).thenReturn(Optional.of(client));
        when(workouts.findByClientIdOrderByDate(1L)).thenAnswer(i -> List.copyOf(entries));
        when(workouts.saveAndFlush(any(Workout.class))).thenAnswer(i -> { Workout w = i.getArgument(0); entries.add(w); return w; });
        var api = new WorkoutController(users, workouts);
        var first = new WorkoutController.Entry(1, 1, "full_body", 60, 12, 250);
        var second = new WorkoutController.Entry(1, 2, "back", 45, 10, 190);
        assertThrows(ResponseStatusException.class, () -> api.confirm(client::getEmail, second));
        assertEquals(1, api.confirm(client::getEmail, first).sessions().size());
        assertEquals(1, api.confirm(client::getEmail, first).sessions().size());
        verify(workouts, times(1)).saveAndFlush(any());
        entries.clear();
        client.setCreatedAt(start.minusDays(1));
        assertThrows(ResponseStatusException.class, () -> api.confirm(client::getEmail, first));
        assertEquals(2, api.confirm(client::getEmail, second).sessions().get(0).getDay());
        client.setCreatedAt(start.minusDays(14));
        assertThrows(ResponseStatusException.class, () -> api.confirm(client::getEmail, first));
        assertEquals(2, WorkoutController.trialDay(LocalDate.of(2026,3,29), LocalDate.of(2026,3,30)));
    }
}
