package com.dorroo.history;

import com.dorroo.common.InvalidRequestException;
import com.dorroo.routine.Routine;
import com.dorroo.routine.RoutineService;
import com.dorroo.user.Role;
import com.dorroo.user.User;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoutineRunServiceTests {
    @Mock
    private RoutineRunRepository repository;
    @Mock
    private RoutineService routineService;
    @InjectMocks
    private RoutineRunService service;

    private User user;
    private Routine routine;

    @BeforeEach
    void setUp() {
        user = User.builder().id(1).email("a@example.com").role(Role.USER).build();
        routine = Routine.builder().id(10).user(user).name("Morgen").color("#0F766E").icon("☀️").build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    private RoutineRunRequest.RoutineRunRequestBuilder validRequest() {
        Instant end = Instant.now();
        return RoutineRunRequest.builder()
                .routineId(10)
                .startedAt(end.minus(Duration.ofMinutes(20)))
                .finishedAt(end)
                .plannedSeconds(1200)
                .actualSeconds(1100)
                .stepsTotal(5)
                .stepsDone(4)
                .stepsSkipped(1);
    }

    @Test
    void record_ShouldSnapshotRoutineAndSave() {
        when(routineService.getOwnedRoutine(10)).thenReturn(routine);
        when(repository.save(any(RoutineRun.class))).thenAnswer(inv -> inv.getArgument(0));

        RoutineRunResponse response = service.record(validRequest().build());

        ArgumentCaptor<RoutineRun> captor = ArgumentCaptor.forClass(RoutineRun.class);
        verify(repository).save(captor.capture());
        RoutineRun saved = captor.getValue();
        assertEquals(user, saved.getUser());
        assertEquals("Morgen", saved.getRoutineName());
        assertEquals("#0F766E", saved.getRoutineColor());
        assertEquals(4, response.getStepsDone());
        assertEquals(1, response.getStepsSkipped());
    }

    @Test
    void record_ShouldClampStepCountsToTotal() {
        when(routineService.getOwnedRoutine(10)).thenReturn(routine);
        when(repository.save(any(RoutineRun.class))).thenAnswer(inv -> inv.getArgument(0));

        RoutineRunResponse response = service.record(validRequest().stepsTotal(3).stepsDone(400).stepsSkipped(9).build());

        assertEquals(3, response.getStepsDone());
        assertEquals(0, response.getStepsSkipped());
    }

    @Test
    void record_ForForeignRoutine_ShouldNotSave() {
        when(routineService.getOwnedRoutine(10)).thenThrow(new EntityNotFoundException("Routine not found"));

        assertThrows(EntityNotFoundException.class, () -> service.record(validRequest().build()));
        verify(repository, never()).save(any());
    }

    @Test
    void record_WithEndBeforeStart_ShouldBeRejected() {
        when(routineService.getOwnedRoutine(10)).thenReturn(routine);
        Instant now = Instant.now();

        assertThrows(InvalidRequestException.class, () ->
                service.record(validRequest().startedAt(now).finishedAt(now.minusSeconds(60)).build()));
        verify(repository, never()).save(any());
    }

    @Test
    void delete_OfOtherUsersRun_ShouldThrowNotFound() {
        when(repository.findByIdAndUser_Id(5, 1)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.delete(5));
        verify(repository, never()).delete(any());
    }
}
