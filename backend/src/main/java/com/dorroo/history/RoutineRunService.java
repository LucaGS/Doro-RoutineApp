package com.dorroo.history;

import com.dorroo.common.InvalidRequestException;
import com.dorroo.routine.Routine;
import com.dorroo.routine.RoutineService;
import com.dorroo.user.CurrentUser;
import com.dorroo.user.User;
import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@AllArgsConstructor
@Service
public class RoutineRunService {
    /** Wie weit der Verlauf höchstens zurückgeht. */
    static final int MAX_DAYS = 400;

    private final RoutineRunRepository repository;
    private final RoutineService routineService;

    public RoutineRunResponse record(RoutineRunRequest request) {
        User user = CurrentUser.get();
        // Wirft 404, wenn die Routine nicht dem Benutzer gehört.
        Routine routine = routineService.getOwnedRoutine(request.getRoutineId());

        if (request.getFinishedAt().isBefore(request.getStartedAt())) {
            throw new InvalidRequestException("Ende liegt vor dem Start");
        }
        if (request.getFinishedAt().isAfter(Instant.now().plus(Duration.ofMinutes(5)))) {
            throw new InvalidRequestException("Ende liegt in der Zukunft");
        }
        int total = orZero(request.getStepsTotal());
        int done = Math.min(orZero(request.getStepsDone()), total);
        int skipped = Math.min(orZero(request.getStepsSkipped()), total - done);

        RoutineRun run = RoutineRun.builder()
                .user(user)
                .routineId(routine.getId())
                .routineName(routine.getName())
                .routineColor(routine.getColor())
                .routineIcon(routine.getIcon())
                .startedAt(request.getStartedAt())
                .finishedAt(request.getFinishedAt())
                .plannedSeconds(orZero(request.getPlannedSeconds()))
                .actualSeconds(orZero(request.getActualSeconds()))
                .stepsTotal(total)
                .stepsDone(done)
                .stepsSkipped(skipped)
                .build();
        return toResponse(repository.save(run));
    }

    public List<RoutineRunResponse> list(int days) {
        int clamped = Math.max(1, Math.min(days, MAX_DAYS));
        Instant after = Instant.now().minus(Duration.ofDays(clamped));
        return repository.findAllByUser_IdAndFinishedAtAfterOrderByFinishedAtDesc(CurrentUser.get().getId(), after)
                .stream()
                .map(RoutineRunService::toResponse)
                .toList();
    }

    public void delete(int id) {
        RoutineRun run = repository.findByIdAndUser_Id(id, CurrentUser.get().getId())
                .orElseThrow(() -> new EntityNotFoundException("Run not found"));
        repository.delete(run);
    }

    private static int orZero(Integer value) {
        return value == null ? 0 : value;
    }

    static RoutineRunResponse toResponse(RoutineRun run) {
        return RoutineRunResponse.builder()
                .id(run.getId())
                .routineId(run.getRoutineId())
                .routineName(run.getRoutineName())
                .routineColor(run.getRoutineColor())
                .routineIcon(run.getRoutineIcon())
                .startedAt(run.getStartedAt())
                .finishedAt(run.getFinishedAt())
                .plannedSeconds(run.getPlannedSeconds())
                .actualSeconds(run.getActualSeconds())
                .stepsTotal(run.getStepsTotal())
                .stepsDone(run.getStepsDone())
                .stepsSkipped(run.getStepsSkipped())
                .build();
    }
}
