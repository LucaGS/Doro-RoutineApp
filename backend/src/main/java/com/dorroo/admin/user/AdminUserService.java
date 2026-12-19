package com.dorroo.admin.user;

import com.dorroo.admin.audit.AdminAuditService;
import com.dorroo.common.InvalidRequestException;
import com.dorroo.device.DeviceTokenRepository;
import com.dorroo.history.RoutineRun;
import com.dorroo.push.PushService;
import com.dorroo.routine.Routine;
import com.dorroo.user.Plan;
import com.dorroo.user.Role;
import com.dorroo.admin.auth.AdminAuthController;
import com.dorroo.user.User;
import com.dorroo.user.UserRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AdminUserService {
    private static final Set<String> SORTABLE = Set.of("id", "email", "firstname", "createdAt", "lastSeenAt", "premiumUntil");

    private final UserRepository userRepository;
    private final DeviceTokenRepository deviceTokenRepository;
    private final PushService pushService;
    private final AdminAuditService auditService;
    private final EntityManager em;

    public record UserSummary(Integer id, String firstname, String lastname, String email, Instant createdAt,
                              Instant lastSeenAt, Plan plan, Instant premiumUntil, boolean premiumActive,
                              boolean blocked, Role role, long routines, long runs, Instant lastRunAt, long devices) {
    }

    public record PageResult<T>(List<T> items, long total, int page, int size) {
    }

    public record RoutineView(Integer id, String name, String icon, String color, Integer scheduleDays,
                              String scheduleTime, Boolean reminderEnabled, long steps, long minutes) {
    }

    public record RunView(Integer id, String routineName, String routineIcon, Instant finishedAt,
                          Integer plannedSeconds, Integer actualSeconds, Integer stepsTotal, Integer stepsDone,
                          Integer stepsSkipped) {
    }

    public record UserDetail(UserSummary user, long starsEarned, long starsSpent, long rewards,
                             List<RoutineView> routines, List<RunView> recentRuns, List<String> promoCodes) {
    }

    public record PlanRequest(Plan plan, Instant premiumUntil, Integer addDays) {
    }

    @Transactional(readOnly = true)
    public PageResult<UserSummary> search(String q, String plan, String status, int page, int size, String sort, String dir) {
        size = Math.max(1, Math.min(size, 200));
        page = Math.max(0, page);
        String sortField = SORTABLE.contains(sort) ? sort : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(dir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Page<User> result = userRepository.findAll(filter(q, plan, status),
                PageRequest.of(page, size, Sort.by(new Sort.Order(direction, sortField).nullsLast(), Sort.Order.asc("id"))));
        return new PageResult<>(summarize(result.getContent()), result.getTotalElements(), page, size);
    }

    /** Alle passenden Benutzer, für den CSV-Export. */
    @Transactional(readOnly = true)
    public List<UserSummary> all(String q, String plan, String status) {
        return summarize(userRepository.findAll(filter(q, plan, status), Sort.by("id")));
    }

    static Specification<User> filter(String q, String plan, String status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
                List<Predicate> any = new ArrayList<>(List.of(
                        cb.like(cb.lower(root.get("email")), like),
                        cb.like(cb.lower(cb.coalesce(root.get("firstname"), "")), like),
                        cb.like(cb.lower(cb.coalesce(root.get("lastname"), "")), like)));
                if (q.trim().matches("\\d{1,9}")) {
                    any.add(cb.equal(root.get("id"), Integer.parseInt(q.trim())));
                }
                predicates.add(cb.or(any.toArray(Predicate[]::new)));
            }
            Predicate premiumActive = cb.and(cb.equal(root.get("plan"), Plan.PREMIUM),
                    cb.or(cb.isNull(root.get("premiumUntil")), cb.greaterThan(root.get("premiumUntil"), Instant.now())));
            if ("PREMIUM".equalsIgnoreCase(plan)) {
                predicates.add(premiumActive);
            } else if ("FREE".equalsIgnoreCase(plan)) {
                predicates.add(cb.not(premiumActive));
            }
            if ("admin".equalsIgnoreCase(status)) {
                predicates.add(cb.equal(root.get("role"), Role.ADMIN));
            } else if ("blocked".equalsIgnoreCase(status)) {
                predicates.add(cb.isTrue(root.get("disabled")));
            } else if ("active".equalsIgnoreCase(status)) {
                predicates.add(cb.or(cb.isNull(root.get("disabled")), cb.isFalse(root.get("disabled"))));
            } else if ("inactive30".equalsIgnoreCase(status)) {
                predicates.add(cb.or(cb.isNull(root.get("lastSeenAt")),
                        cb.lessThan(root.get("lastSeenAt"), Instant.now().minus(Duration.ofDays(30)))));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private List<UserSummary> summarize(List<User> users) {
        if (users.isEmpty()) {
            return List.of();
        }
        List<Integer> ids = users.stream().map(User::getId).toList();
        Map<Integer, Long> routines = countBy("select r.user.id, count(r) from Routine r where r.user.id in :ids group by r.user.id", ids);
        Map<Integer, Long> devices = countBy("select d.user.id, count(d) from DeviceToken d where d.user.id in :ids group by d.user.id", ids);
        Map<Integer, Long> runs = new HashMap<>();
        Map<Integer, Instant> lastRun = new HashMap<>();
        for (Object[] row : em.createQuery("select r.user.id, count(r), max(r.finishedAt) from RoutineRun r "
                        + "where r.user.id in :ids group by r.user.id", Object[].class)
                .setParameter("ids", ids).getResultList()) {
            runs.put((Integer) row[0], ((Number) row[1]).longValue());
            lastRun.put((Integer) row[0], (Instant) row[2]);
        }
        return users.stream().map(u -> new UserSummary(u.getId(), u.getFirstname(), u.getLastname(), u.getEmail(),
                u.getCreatedAt(), u.getLastSeenAt(), u.currentPlan(), u.getPremiumUntil(), u.isPremiumActive(),
                u.isDisabled(), u.getRole(), routines.getOrDefault(u.getId(), 0L), runs.getOrDefault(u.getId(), 0L),
                lastRun.get(u.getId()), devices.getOrDefault(u.getId(), 0L))).toList();
    }

    private Map<Integer, Long> countBy(String jpql, List<Integer> ids) {
        Map<Integer, Long> map = new HashMap<>();
        for (Object[] row : em.createQuery(jpql, Object[].class).setParameter("ids", ids).getResultList()) {
            map.put((Integer) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }

    private User find(Integer id) {
        return userRepository.findById(id).orElseThrow(EntityNotFoundException::new);
    }

    @Transactional(readOnly = true)
    public UserDetail detail(Integer id) {
        User user = find(id);
        UserSummary summary = summarize(List.of(user)).getFirst();

        Map<Integer, long[]> stepStats = new HashMap<>();
        for (Object[] row : em.createQuery("select a.routine.id, count(a), coalesce(sum(a.duration), 0) from Activity a "
                        + "where a.routine.user.id = :id group by a.routine.id", Object[].class)
                .setParameter("id", id).getResultList()) {
            stepStats.put((Integer) row[0], new long[]{((Number) row[1]).longValue(), ((Number) row[2]).longValue()});
        }
        List<RoutineView> routines = em.createQuery("select r from Routine r where r.user.id = :id order by r.position, r.id",
                        Routine.class)
                .setParameter("id", id).getResultList().stream()
                .map(r -> {
                    long[] s = stepStats.getOrDefault(r.getId(), new long[]{0, 0});
                    return new RoutineView(r.getId(), r.getName(), r.getIcon(), r.getColor(), r.getScheduleDays(),
                            r.getScheduleTime(), r.getReminderEnabled(), s[0], s[1]);
                }).toList();
        List<RunView> runs = em.createQuery("select r from RoutineRun r where r.user.id = :id order by r.finishedAt desc", RoutineRun.class)
                .setParameter("id", id).setMaxResults(20).getResultList().stream()
                .map(r -> new RunView(r.getId(), r.getRoutineName(), r.getRoutineIcon(), r.getFinishedAt(),
                        r.getPlannedSeconds(), r.getActualSeconds(), r.getStepsTotal(), r.getStepsDone(), r.getStepsSkipped()))
                .toList();
        long earned = em.createQuery("select coalesce(sum(r.stepsDone), 0) from RoutineRun r where r.user.id = :id", Long.class)
                .setParameter("id", id).getSingleResult();
        long spent = em.createQuery("select coalesce(sum(r.cost), 0) from RewardRedemption r where r.user.id = :id", Long.class)
                .setParameter("id", id).getSingleResult();
        long rewards = em.createQuery("select count(r) from Reward r where r.user.id = :id", Long.class)
                .setParameter("id", id).getSingleResult();
        List<String> promos = em.createQuery("select p.promoCode.code from PromoRedemption p where p.user.id = :id "
                        + "order by p.redeemedAt desc", String.class)
                .setParameter("id", id).getResultList();
        return new UserDetail(summary, earned, spent, rewards, routines, runs, promos);
    }

    @Transactional
    public UserDetail setPlan(Integer id, PlanRequest request) {
        User user = find(id);
        if (request.plan() == null) {
            throw new InvalidRequestException("Plan fehlt");
        }
        if (request.plan() == Plan.FREE) {
            user.setPlan(Plan.FREE);
            user.setPremiumUntil(null);
        } else if (request.addDays() != null) {
            if (request.addDays() < 1 || request.addDays() > 3650) {
                throw new InvalidRequestException("Tage: 1 bis 3650");
            }
            user.extendPremium(request.addDays());
        } else {
            user.setPlan(Plan.PREMIUM);
            user.setPremiumUntil(request.premiumUntil());
        }
        userRepository.save(user);
        auditService.record("user.plan", id, user.currentPlan() + (user.getPremiumUntil() == null ? "" : " bis " + user.getPremiumUntil()));
        return detail(id);
    }

    /** Vergibt oder entzieht die Admin-Rolle. Die eigene Rolle kann man sich nicht nehmen. */
    @Transactional
    public UserDetail setRole(Integer id, Role role) {
        if (role == null) {
            throw new InvalidRequestException("Rolle fehlt");
        }
        User user = find(id);
        if (role != Role.ADMIN && id.equals(AdminAuthController.current().userId())) {
            throw new InvalidRequestException("Die eigene Admin-Rolle kann man nicht entziehen");
        }
        if (user.getRole() != role) {
            user.setRole(role);
            userRepository.save(user);
            auditService.record(role == Role.ADMIN ? "user.admin.grant" : "user.admin.revoke", id, user.getEmail());
        }
        return detail(id);
    }

    @Transactional
    public UserDetail setBlocked(Integer id, boolean blocked) {
        User user = find(id);
        if (blocked && id.equals(AdminAuthController.current().userId())) {
            throw new InvalidRequestException("Das eigene Konto kann man nicht sperren");
        }
        user.setDisabled(blocked);
        if (blocked) {
            user.setTokenVersion(user.currentTokenVersion() + 1);
            deviceTokenRepository.deleteAllByUser_Id(id);
        }
        userRepository.save(user);
        auditService.record(blocked ? "user.block" : "user.unblock", id, user.getEmail());
        return detail(id);
    }

    /** Meldet den Benutzer auf allen Geräten ab. */
    @Transactional
    public UserDetail logoutEverywhere(Integer id) {
        User user = find(id);
        user.setTokenVersion(user.currentTokenVersion() + 1);
        deviceTokenRepository.deleteAllByUser_Id(id);
        userRepository.save(user);
        auditService.record("user.logout", id, user.getEmail());
        return detail(id);
    }

    public PushService.Result push(Integer id, String title, String body) {
        User user = find(id);
        PushService.Result result = pushService.sendToUser(user, title, body, Map.of("kind", "admin"));
        auditService.record("user.push", id, title + " (" + result.sent() + "/" + result.devices() + ")");
        return result;
    }

    /** Löscht den Benutzer mit allen Daten (z. B. DSGVO-Löschanfrage). */
    @Transactional
    public void delete(Integer id) {
        User user = find(id);
        if (id.equals(AdminAuthController.current().userId())) {
            throw new InvalidRequestException("Das eigene Konto kann man hier nicht löschen");
        }
        em.createQuery("delete from Activity a where a.routine.id in (select r.id from Routine r where r.user.id = :id)")
                .setParameter("id", id).executeUpdate();
        for (String entity : List.of("Routine", "RoutineRun", "RewardRedemption", "Reward", "DeviceToken", "PromoRedemption")) {
            em.createQuery("delete from " + entity + " e where e.user.id = :id").setParameter("id", id).executeUpdate();
        }
        em.flush();
        em.clear();
        userRepository.deleteById(id);
        auditService.record("user.delete", id, user.getEmail());
    }
}
