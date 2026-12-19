package com.dorroo.activity;

import com.dorroo.routine.Routine;
import com.dorroo.routine.RoutineRepository;
import com.dorroo.user.Role;
import com.dorroo.user.User;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActivityServiceTests {
    @Mock
    private ActivityRepository activityRepository;
    @Mock
    private RoutineRepository routineRepository;
    @InjectMocks
    private ActivityService activityService;

    private User user;
    private Routine ownRoutine;
    private Activity ownActivity;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1).email("a@example.com").role(Role.USER).build();
        ownRoutine = Routine.builder().id(10).user(user).name("Morgen").build();
        ownActivity = Activity.builder().id(100).routine(ownRoutine).name("Zähne").position(0).build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getAllForRoutine_OfOtherUser_ShouldThrowNotFound() {
        when(routineRepository.findByIdAndUser_Id(20, 1)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> activityService.getAllForRoutine(20));
        verify(activityRepository, never()).findAllByRoutine_Id(any());
    }

    @Test
    void getAllForRoutine_OwnRoutine_ShouldReturnActivities() {
        when(routineRepository.findByIdAndUser_Id(10, 1)).thenReturn(Optional.of(ownRoutine));
        when(activityRepository.findAllByRoutine_Id(10)).thenReturn(List.of(ownActivity));

        List<ActivityResponse> result = activityService.getAllForRoutine(10);

        assertEquals(1, result.size());
        assertEquals(100, result.get(0).getId());
    }

    @Test
    void create_InOtherUsersRoutine_ShouldThrowNotFoundAndNotSave() {
        ActivityRequest request = ActivityRequest.builder().routineId(20).name("x").build();
        when(routineRepository.findByIdAndUser_Id(20, 1)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> activityService.create(request));
        verify(activityRepository, never()).save(any());
    }

    @Test
    void update_OtherUsersActivity_ShouldThrowNotFoundAndNotSave() {
        ActivityChangeRequest request = new ActivityChangeRequest();
        request.setId(200);
        when(activityRepository.findByIdAndRoutine_User_Id(200, 1)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> activityService.update(request));
        verify(activityRepository, never()).save(any());
    }

    @Test
    void update_OwnActivity_ShouldSaveChanges() {
        ActivityChangeRequest request = new ActivityChangeRequest();
        request.setId(100);
        request.setName("Duschen");
        when(activityRepository.findByIdAndRoutine_User_Id(100, 1)).thenReturn(Optional.of(ownActivity));

        activityService.update(request);

        assertEquals("Duschen", ownActivity.getName());
        verify(activityRepository).save(ownActivity);
    }

    @Test
    void delete_OtherUsersActivity_ShouldThrowNotFoundAndNotDelete() {
        when(activityRepository.findByIdAndRoutine_User_Id(200, 1)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> activityService.delete(200));
        verify(activityRepository, never()).delete(any(Activity.class));
    }

    @Test
    void updatePositions_WithOtherUsersActivity_ShouldThrowNotFound() {
        PositionChangeRequest foreign = PositionChangeRequest.builder().activityId(200).position(1).build();
        when(activityRepository.findByIdAndRoutine_User_Id(200, 1)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> activityService.updatePositions(List.of(foreign)));
        verify(activityRepository, never()).save(any());
    }
}
