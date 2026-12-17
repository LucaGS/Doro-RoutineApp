package com.goaps.Routine;

import com.goaps.activity.ActivityService;
import com.goaps.routine.*;
import com.goaps.user.Role;
import com.goaps.user.User;
import com.goaps.user.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RoutineServiceTests {
    @Mock
    private RoutineRepository routineRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ActivityService activityService;
    @Mock
    private SecurityContext securityContext;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private RoutineService routineService;

    private User testUser;
    private Routine testRoutine;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1)
                .email("test@example.com")
                .password("password")
                .role(Role.USER)
                .build();

        testRoutine = Routine.builder()
                .id(1)
                .name("Test Routine")
                .description("Test Description")
                .user(testUser)
                .build();

        // Setup security context
        when(securityContext.getAuthentication()).thenReturn(authentication);
        SecurityContextHolder.setContext(securityContext);
        when(authentication.getPrincipal()).thenReturn(testUser);
    }

    @Test
    void createRoutine_ShouldCreateAndReturnRoutine() {
        // Arrange
        RoutineRequest request = RoutineRequest.builder()
                .name("New Routine")
                .description("New Description")
                .build();
        when(routineRepository.save(any(Routine.class))).thenReturn(testRoutine);

        // Act
        RoutineResponse response = routineService.create(request);

        // Assert
        assertNotNull(response);
        assertEquals(testRoutine.getId(), response.getId());
        assertEquals(testRoutine.getName(), response.getName());
        assertEquals(testRoutine.getDescription(), response.getDescription());
        verify(routineRepository).save(any(Routine.class));
    }

    @Test
    void listAllUserRoutines_ShouldReturnUserRoutines() {
        // Arrange
        List<Routine> routines = Arrays.asList(testRoutine);
        when(routineRepository.findAllByUser_Id(testUser.getId())).thenReturn(routines);

        // Act
        List<RoutineResponse> response = routineService.listAllUserRoutines();

        // Assert
        assertNotNull(response);
        assertEquals(1, response.size());
        assertEquals(testRoutine.getId(), response.get(0).getId());
        assertEquals(testRoutine.getName(), response.get(0).getName());
        assertEquals(testRoutine.getDescription(), response.get(0).getDescription());
    }

    @Test
    void updateRoutine_OfOtherUser_ShouldThrowNotFoundAndNotSave() {
        RoutineChangeRequest request = RoutineChangeRequest.builder().id(99).name("Hacked").description("Hacked").build();
        when(routineRepository.findByIdAndUser_Id(99, testUser.getId())).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> routineService.update(request));
        verify(routineRepository, never()).save(any(Routine.class));
    }

    @Test
    void deleteRoutine_OfOtherUser_ShouldThrowNotFoundAndNotDelete() {
        when(routineRepository.findByIdAndUser_Id(99, testUser.getId())).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> routineService.delete(99));
        verify(routineRepository, never()).delete(any(Routine.class));
        verifyNoInteractions(activityService);
    }

    @Test
    void deleteRoutine_OwnRoutine_ShouldDeleteRoutineAndActivities() {
        when(routineRepository.findByIdAndUser_Id(1, testUser.getId())).thenReturn(Optional.of(testRoutine));

        routineService.delete(1);

        verify(activityService).delete(testRoutine);
        verify(routineRepository).delete(testRoutine);
    }

    @Test
    void updateRoutine_WithoutNewFields_ShouldKeepColorAndSchedule() {
        testRoutine.setColor("#0F766E");
        testRoutine.setScheduleDays(31);
        testRoutine.setScheduleTime("07:30");
        when(routineRepository.findByIdAndUser_Id(1, testUser.getId())).thenReturn(Optional.of(testRoutine));

        routineService.update(RoutineChangeRequest.builder().id(1).name("Neu").description("D").build());

        assertEquals("Neu", testRoutine.getName());
        assertEquals("#0F766E", testRoutine.getColor());
        assertEquals(31, testRoutine.getScheduleDays());
        assertEquals("07:30", testRoutine.getScheduleTime());
    }

    @Test
    void updateRoutine_WithEmptyValues_ShouldClearColorAndSchedule() {
        testRoutine.setColor("#0F766E");
        testRoutine.setScheduleDays(31);
        testRoutine.setScheduleTime("07:30");
        when(routineRepository.findByIdAndUser_Id(1, testUser.getId())).thenReturn(Optional.of(testRoutine));

        routineService.update(RoutineChangeRequest.builder()
                .id(1).name("Neu").description("D").color("").scheduleDays(0).scheduleTime("").reminderEnabled(false)
                .build());

        assertNull(testRoutine.getColor());
        assertEquals(0, testRoutine.getScheduleDays());
        assertNull(testRoutine.getScheduleTime());
        assertFalse(testRoutine.getReminderEnabled());
    }

    @Test
    void listAllUserRoutines_ShouldSortByPositionAndAddSummary() {
        Routine a = Routine.builder().id(1).name("A").user(testUser).position(2).build();
        Routine b = Routine.builder().id(2).name("B").user(testUser).position(0).build();
        Routine c = Routine.builder().id(3).name("C").user(testUser).build();
        when(routineRepository.findAllByUser_Id(testUser.getId())).thenReturn(Arrays.asList(a, c, b));
        when(activityService.summarizeForUser(testUser.getId()))
                .thenReturn(java.util.Map.of(1, new ActivityService.RoutineSummary(3, 25)));

        List<RoutineResponse> result = routineService.listAllUserRoutines();

        assertEquals(List.of(2, 1, 3), result.stream().map(RoutineResponse::getId).toList());
        RoutineResponse first = result.get(1);
        assertEquals(3, first.getActivityCount());
        assertEquals(25, first.getTotalDuration());
        assertEquals(0, result.get(0).getActivityCount());
    }

    @Test
    void updateOrder_ShouldAssignPositionsAndIgnoreForeignIds() {
        Routine a = Routine.builder().id(1).name("A").user(testUser).build();
        Routine b = Routine.builder().id(2).name("B").user(testUser).build();
        Routine c = Routine.builder().id(3).name("C").user(testUser).build();
        when(routineRepository.findAllByUser_Id(testUser.getId())).thenReturn(Arrays.asList(a, b, c));

        routineService.updateOrder(List.of(3, 99, 1));

        assertEquals(0, c.getPosition());
        assertEquals(1, a.getPosition());
        assertEquals(2, b.getPosition());
        verify(routineRepository).saveAll(any());
    }

    @Test
    void createRoutine_ShouldPlaceNewRoutineBelowOlderOnesWithoutPosition() {
        Routine a = Routine.builder().id(5).name("A").user(testUser).build();
        Routine b = Routine.builder().id(2).name("B").user(testUser).build();
        when(routineRepository.findAllByUser_Id(testUser.getId())).thenReturn(Arrays.asList(a, b));
        when(routineRepository.save(any(Routine.class))).thenAnswer(inv -> inv.getArgument(0));

        RoutineResponse response = routineService.create(RoutineRequest.builder().name("Neu").build());

        assertEquals(0, b.getPosition());
        assertEquals(1, a.getPosition());
        assertEquals(2, response.getPosition());
    }
}
