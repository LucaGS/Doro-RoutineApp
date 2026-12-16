// Paketdefinition: Diese Klasse gehört zum "routine"-Modul der Anwendung
package com.goaps.routine;

// Importiert benötigte Klassen aus anderen Modulen und Bibliotheken
import com.goaps.activity.Activity;
import com.goaps.activity.ActivityService;
import com.goaps.user.CurrentUser;
import com.goaps.user.User;
import jakarta.persistence.EntityNotFoundException;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

// Lombok-Annotation: Generiert automatisch einen Konstruktor mit allen Feldern
@AllArgsConstructor

// Spring-Annotation: Markiert diese Klasse als Service-Komponente für Dependency Injection
@Service
public class RoutineService {

    // Repository zur Datenbankinteraktion für Routinen (CRUD-Operationen)
    private final RoutineRepository repository;
    private final ActivityService activityService;
    /**
     * Erstellt eine neue Routine basierend auf den übergebenen Daten im RoutineRequest.
     * Die Routine wird dem aktuell eingeloggten Benutzer zugewiesen.
     *
     * @param request Objekt, das die Eingabedaten für die Routineerstellung enthält (Name, Beschreibung)
     * @return Die erstellte und in der Datenbank gespeicherte Routine
     */
    public RoutineResponse create(RoutineRequest request) {
        // Ermittelt den aktuell authentifizierten Benutzer aus dem Security Context
        User user = CurrentUser.get();

        // Erstellt ein neues Routine-Objekt mit Name, Beschreibung und zugehörigem Benutzer
        var routine = Routine.builder()
                .name(request.getName())               // Name der Routine
                .description(request.getDescription()) // Beschreibung der Routine
                .user(user)                            // Verknüpfung zur User-Entität
                .color(blankToNull(request.getColor()))
                .icon(blankToNull(request.getIcon()))
                .scheduleDays(request.getScheduleDays() == null ? 0 : request.getScheduleDays())
                .scheduleTime(blankToNull(request.getScheduleTime()))
                .reminderEnabled(Boolean.TRUE.equals(request.getReminderEnabled()))
                .build();

        // Speichert die Routine in der Datenbank und gibt das gespeicherte Objekt zurück
        routine = repository.save(routine);
        return toResponse(routine);
    }

    /**
     * Gibt eine Liste aller Routinen zurück, die dem aktuell angemeldeten Benutzer gehören.
     *
     * @return Liste von Routine-Objekten, die vom eingeloggten Benutzer erstellt wurden
     */
    public List<RoutineResponse> listAllUserRoutines() {
        // Holt den aktuell eingeloggten Benutzer
        User user = CurrentUser.get();

        // Filtert Routinen nach Benutzer und mappt sie in RoutineResponse
        return repository.findAllByUser_Id(user.getId())
                .stream()
                .map(RoutineService::toResponse)
                .collect(Collectors.toList());
    }
   
    /**
     * Lädt eine Routine nur, wenn sie dem aktuell eingeloggten Benutzer gehört.
     * Fremde und nicht vorhandene Routinen werden gleich behandelt (404).
     */
    public Routine getOwnedRoutine(Integer id) {
        User user = CurrentUser.get();
        if (id == null) {
            throw new EntityNotFoundException("Routine not found");
        }
        return repository.findByIdAndUser_Id(id, user.getId())
                .orElseThrow(() -> new EntityNotFoundException("Routine not found"));
    }

    public void delete(int id) {
        Routine routine = getOwnedRoutine(id);
        activityService.delete(routine);
        repository.delete(routine);
    }

    public void update(RoutineChangeRequest request) {
        Routine routine = getOwnedRoutine(request.getId());
        routine.setDescription(request.getDescription());
        routine.setName(request.getName());
        // Neue Felder nur übernehmen, wenn sie mitgeschickt werden. So löschen
        // ältere App-Versionen, die nur Name und Beschreibung kennen, keine
        // Farben oder Zeitpläne. Leerer Text bzw. 0 entfernt einen Wert.
        if (request.getColor() != null) routine.setColor(blankToNull(request.getColor()));
        if (request.getIcon() != null) routine.setIcon(blankToNull(request.getIcon()));
        if (request.getScheduleDays() != null) routine.setScheduleDays(request.getScheduleDays());
        if (request.getScheduleTime() != null) routine.setScheduleTime(blankToNull(request.getScheduleTime()));
        if (request.getReminderEnabled() != null) routine.setReminderEnabled(request.getReminderEnabled());
        repository.save(routine);
    }

    static RoutineResponse toResponse(Routine routine) {
        return RoutineResponse.builder()
                .id(routine.getId())
                .name(routine.getName())
                .description(routine.getDescription())
                .color(routine.getColor())
                .icon(routine.getIcon())
                .scheduleDays(routine.getScheduleDays() == null ? 0 : routine.getScheduleDays())
                .scheduleTime(routine.getScheduleTime())
                .reminderEnabled(Boolean.TRUE.equals(routine.getReminderEnabled()))
                .build();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
