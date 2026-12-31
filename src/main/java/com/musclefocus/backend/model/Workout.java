package com.musclefocus.backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Entity
@Table(name = "workout_confirmations", uniqueConstraints = @UniqueConstraint(columnNames = {"client_id", "date"}))
@Getter
@NoArgsConstructor
public class Workout {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) @JsonIgnore
    private Long id;
    @Column(name = "client_id", nullable = false) @JsonIgnore
    private Long clientId;
    @Column(nullable = false)
    private LocalDate date;
    private int week;
    private int day;
    private String splitType;
    private int durationMin;
    private int sets;
    private int kcal;

    public Workout(Long clientId, LocalDate date, int week, int day, String splitType, int durationMin, int sets, int kcal) {
        this.clientId = clientId;
        this.date = date;
        this.week = week;
        this.day = day;
        this.splitType = splitType;
        this.durationMin = durationMin;
        this.sets = sets;
        this.kcal = kcal;
    }
}
