package com.goaps.activity;

import com.goaps.routine.Routine;
import com.goaps.routine.RoutineRepository;
import com.goaps.user.CurrentUser;
import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@AllArgsConstructor
@Service
public class ActivityService {
    private final ActivityRepository activityRepository;
    private final RoutineRepository routineRepository;

    /**
     * Lädt eine Routine nur, wenn sie dem aktuell eingeloggten Benutzer gehört.
     */
    private Routine getOwnedRoutine(Integer routineId) {
        if (routineId == null) {
            throw new EntityNotFoundException("Routine not found");
        }
        return routineRepository.findByIdAndUser_Id(routineId, CurrentUser.get().getId())
                .orElseThrow(() -> new EntityNotFoundException("Routine not found"));
    }

    /**
     * Lädt eine Aktivität nur, wenn ihre Routine dem aktuell eingeloggten Benutzer gehört.
     */
    private Activity getOwnedActivity(Integer activityId) {
        if (activityId == null) {
            throw new EntityNotFoundException("Activity not found");
        }
        return activityRepository.findByIdAndRoutine_User_Id(activityId, CurrentUser.get().getId())
                .orElseThrow(() -> new EntityNotFoundException("Activity not found"));
    }

    public ActivityResponse create(ActivityRequest request){
        Routine routine = getOwnedRoutine(request.getRoutineId());

        Activity activity = Activity.builder()
                .routine(routine)
                .position(request.getPosition())
                .name(request.getName())
                .description(request.getDescription())
                .duration(request.getDuration())
                .icon(request.getIcon() == null || request.getIcon().isBlank() ? null : request.getIcon().trim())
                .imageName(request.getImgName() == null || request.getImgName().isBlank() ? null : request.getImgName().trim())
                .spotifyUri(blankToNull(request.getSpotifyUri()))
                .spotifyTitle(blankToNull(request.getSpotifyUri()) == null ? null : blankToNull(request.getSpotifyTitle()))
                .cuePercent(request.getCuePercent())
                .cueSound(Activity.blankToNull(request.getCueSound()))
                .endSound(Activity.blankToNull(request.getEndSound()))
                .build();

       activity =  activityRepository.save(activity);

       return toResponse(activity);
    }

    /** Schritte und Gesamtdauer je Routine des Benutzers, Schlüssel ist die Routinen-ID. */
    public Map<Integer, RoutineSummary> summarizeForUser(Integer userId) {
        Map<Integer, RoutineSummary> result = new HashMap<>();
        for (Object[] row : activityRepository.summarizeByRoutineForUser(userId)) {
            result.put(((Number) row[0]).intValue(),
                    new RoutineSummary(((Number) row[1]).intValue(), ((Number) row[2]).intValue()));
        }
        return result;
    }

    public record RoutineSummary(int activityCount, int totalDuration) {}

    public List<ActivityResponse> getAllForRoutine(int routineId) {
        Routine routine = getOwnedRoutine(routineId);
        return activityRepository.findAllByRoutine_Id(routine.getId()).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public void updatePositions(List<PositionChangeRequest> requests) {
        requests.forEach(request ->{
            Activity activity = getOwnedActivity(request.getActivityId());
            activity.setPosition(request.getPosition());
            activityRepository.save(activity);
        });
    }

    public void update(ActivityChangeRequest request) {
        Activity activity = getOwnedActivity(request.getId());
        activity.updateFrom(request);
        activityRepository.save(activity);
    }

    public void delete (int id){
        Activity activity = getOwnedActivity(id);
        activityRepository.delete(activity);
    }

    /**
     * Löscht alle Aktivitäten einer Routine. Die Besitzprüfung der Routine
     * erfolgt im Aufrufer (RoutineService.delete).
     */
    public void delete (Routine routine){
        List<Activity> activityList = activityRepository.findAllByRoutine_Id(routine.getId());
        activityRepository.deleteAll(activityList);
    }

    private ActivityResponse toResponse(Activity activity) {
        return ActivityResponse.builder()
                .position(activity.getPosition())
                .id(activity.getId())
                .name(activity.getName())
                .description(activity.getDescription())
                .duration(activity.getDuration())
                .icon(activity.getIcon())
                .imageName(activity.getImageName())
                .spotifyUri(activity.getSpotifyUri())
                .spotifyTitle(activity.getSpotifyTitle())
                .cuePercent(activity.getCuePercent())
                .cueSound(activity.getCueSound())
                .endSound(activity.getEndSound())
                .build();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
