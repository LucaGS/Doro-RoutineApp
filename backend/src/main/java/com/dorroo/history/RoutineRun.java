package com.dorroo.history;

import com.dorroo.user.User;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Ein abgeschlossener Durchlauf einer Routine. Name und Farbe werden als
 * Kopie gespeichert, damit der Verlauf erhalten bleibt, auch wenn die
 * Routine später umbenannt oder gelöscht wird.
 */
@Entity
@Table(name = "routine_run", indexes = @Index(name = "idx_routine_run_user_finished", columnList = "user_id, finishedAt"))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoutineRun {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    private Integer routineId;
    private String routineName;
    private String routineColor;
    private String routineIcon;

    private Instant startedAt;
    private Instant finishedAt;

    /** Geplante Gesamtdauer in Sekunden. */
    private Integer plannedSeconds;
    /** Tatsächlich gebrauchte Zeit in Sekunden (ohne Pausen). */
    private Integer actualSeconds;

    private Integer stepsTotal;
    private Integer stepsDone;
    private Integer stepsSkipped;
}
