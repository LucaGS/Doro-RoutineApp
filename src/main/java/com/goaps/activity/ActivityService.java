package com.goaps.activity;

import com.goaps.config.FcmService;
import com.goaps.push.PushService;
import com.goaps.routine.Routine;
import com.goaps.routine.RoutineRepository;
import com.goaps.user.User;
import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@AllArgsConstructor
@Service
public class ActivityService {
    private final ActivityRepository activityRepository;

    @Autowired
    private PushService pushService;

    @Autowired
    private final RoutineRepository routineRepository;
    public ActivityResponse create(ActivityRequest request){
        Routine routine = routineRepository.findById(request.getRoutineId())
                .orElseThrow(() -> new RuntimeException("Routine nicht gefunden"));

        Activity activity = Activity.builder()
                .routine(routine)
                .position(request.getPosition())
                .name(request.getName())
                .description(request.getDescription())
                .duration(request.getDuration())
                .imageName(request.getImgName())
                .build();
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        
        pushService.sendToUser(
                user.getId() ,
                "Hello",
                "New Activity",
                Map.of("foo" ,"bar")
        );

       activity =  activityRepository.save(activity);

       return ActivityResponse.builder()
               .position(activity.getPosition())
               .id(activity.getId())
               .name(activity.getName())
               .description(activity.getDescription())
               .duration(activity.getDuration())
               .imageName(activity.getImageName())
               .build();
    }
    public List<ActivityResponse> getAllForRoutine(int routineId) {
        List<Activity> activities = activityRepository.findAllByRoutine_Id(routineId);
        if (activities == null || activities.isEmpty()) {
            return new ArrayList<>();
        }

        return activities.stream()
                .map(activity -> ActivityResponse.builder()
                        .position(activity.getPosition())
                        .id(activity.getId())
                        .name(activity.getName())
                        .description(activity.getDescription())
                        .duration(activity.getDuration())
                        .imageName(activity.getImageName())
                        .build())
                .collect(Collectors.toList());
    }

    public void updatePositions(List<PositionChangeRequest> requests) {
        User user = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        requests.forEach(request ->{
            Activity activity = activityRepository.findById(request.getActivityId()).orElseThrow();
            activity.setPosition(request.getPosition());
            activityRepository.save(activity);
        });
    }

    public void update(ActivityChangeRequest request) {
        Activity activity = activityRepository.findById(request.getId())
                .orElseThrow(()-> new EntityNotFoundException("Activity not found"));
        activity.updateFrom(request);
    }
    public void delete (int id){
        Activity activity = activityRepository.findById(id)
                .orElseThrow(()-> new EntityNotFoundException("Activity not found"));
        activityRepository.delete(activity);
    }

    public void delete (Routine routine){
        List<Activity> activityList = activityRepository.findAllByRoutine_Id(routine.getId());
        activityRepository.deleteAll(activityList);
    }
}
