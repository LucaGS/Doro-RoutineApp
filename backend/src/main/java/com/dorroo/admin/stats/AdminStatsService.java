package com.dorroo.admin.stats;

import com.dorroo.setting.AppSettingService;
import com.dorroo.user.Plan;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

/**
 * Kennzahlen für das Dashboard. Aktivität wird über abgeschlossene Routinen-Durchläufe
 * und den letzten Login/Refresh der App gemessen. Für die aktuelle Nutzerzahl reicht
 * es, die nötigen Zeilen zu laden und in Java zu gruppieren.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminStatsService {
    static final ZoneId ZONE = ZoneId.of("Europe/Berlin");

    private final EntityManager em;
    private final AppSettingService settings;

    public record Overview(long users, long newUsers7d, long newUsers30d, long active1d, long active7d, long active30d,
                           long premiumUsers, double premiumShare, long blockedUsers, long routines, long activities,
                           long runsTotal, long runs30d, double completionRate30d, double avgRunMinutes30d,
                           long usersWithPush, long rewardsRedeemed30d, long promoRedemptions30d,
                           BigDecimal estimatedMrr, String currency) {
    }

    public record DayPoint(LocalDate date, long signups, long runs, long activeUsers, long redemptions) {
    }

    public record Cohort(LocalDate weekStart, long size, List<Double> retention) {
    }

    public record Usage(long[] runsByHour, long[] runsByWeekday, Map<String, Long> routinesPerUser,
                        Map<String, Double> featureAdoption, double avgStepsPerRoutine,
                        double avgStepMinutes, List<Map<String, Object>> popularRoutineNames) {
    }

    private long count(String jpql, Object... params) {
        var query = em.createQuery(jpql, Long.class);
        for (int i = 0; i < params.length; i += 2) {
            query.setParameter((String) params[i], params[i + 1]);
        }
        Long result = query.getSingleResult();
        return result == null ? 0 : result;
    }

    public Overview overview() {
        Instant now = Instant.now();
        Instant d1 = now.minus(1, ChronoUnit.DAYS);
        Instant d7 = now.minus(7, ChronoUnit.DAYS);
        Instant d30 = now.minus(30, ChronoUnit.DAYS);

        long users = count("select count(u) from User u");
        long premium = count("select count(u) from User u where u.plan = :p and (u.premiumUntil is null or u.premiumUntil > :now)",
                "p", Plan.PREMIUM, "now", now);
        Object[] runStats = em.createQuery("select count(r), coalesce(sum(r.stepsDone), 0), coalesce(sum(r.stepsTotal), 0), "
                        + "coalesce(sum(r.actualSeconds), 0) from RoutineRun r where r.finishedAt >= :t", Object[].class)
                .setParameter("t", d30).getSingleResult();
        long runs30 = ((Number) runStats[0]).longValue();
        long done = ((Number) runStats[1]).longValue();
        long total = ((Number) runStats[2]).longValue();
        long seconds = ((Number) runStats[3]).longValue();

        BigDecimal mrr = settings.getNumber("price.monthly").multiply(BigDecimal.valueOf(premium))
                .setScale(2, RoundingMode.HALF_UP);

        return new Overview(
                users,
                count("select count(u) from User u where u.createdAt >= :t", "t", d7),
                count("select count(u) from User u where u.createdAt >= :t", "t", d30),
                activeSince(d1), activeSince(d7), activeSince(d30),
                premium,
                users == 0 ? 0 : round((double) premium / users),
                count("select count(u) from User u where u.disabled = true"),
                count("select count(r) from Routine r"),
                count("select count(a) from Activity a"),
                count("select count(r) from RoutineRun r"),
                runs30,
                total == 0 ? 0 : round((double) done / total),
                runs30 == 0 ? 0 : round(seconds / 60.0 / runs30),
                count("select count(distinct d.user.id) from DeviceToken d"),
                count("select count(r) from RewardRedemption r where r.redeemedAt >= :t", "t", d30),
                count("select count(p) from PromoRedemption p where p.redeemedAt >= :t", "t", d30),
                mrr,
                settings.get("currency"));
    }

    /** Benutzer mit Login/Refresh oder abgeschlossenem Durchlauf seit t. */
    private long activeSince(Instant t) {
        Set<Integer> ids = new HashSet<>(em.createQuery("select u.id from User u where u.lastSeenAt >= :t", Integer.class)
                .setParameter("t", t).getResultList());
        ids.addAll(em.createQuery("select distinct r.user.id from RoutineRun r where r.finishedAt >= :t", Integer.class)
                .setParameter("t", t).getResultList());
        return ids.size();
    }

    public List<DayPoint> timeseries(int days) {
        days = Math.max(7, Math.min(days, 365));
        LocalDate today = LocalDate.now(ZONE);
        LocalDate first = today.minusDays(days - 1L);
        Instant from = first.atStartOfDay(ZONE).toInstant();

        Map<LocalDate, Long> signups = new HashMap<>();
        for (Instant t : em.createQuery("select u.createdAt from User u where u.createdAt >= :t", Instant.class)
                .setParameter("t", from).getResultList()) {
            signups.merge(day(t), 1L, Long::sum);
        }
        Map<LocalDate, Long> runs = new HashMap<>();
        Map<LocalDate, Set<Integer>> active = new HashMap<>();
        for (Object[] row : em.createQuery("select r.user.id, r.finishedAt from RoutineRun r where r.finishedAt >= :t", Object[].class)
                .setParameter("t", from).getResultList()) {
            LocalDate d = day((Instant) row[1]);
            runs.merge(d, 1L, Long::sum);
            active.computeIfAbsent(d, k -> new HashSet<>()).add((Integer) row[0]);
        }
        Map<LocalDate, Long> redemptions = new HashMap<>();
        for (Instant t : em.createQuery("select r.redeemedAt from RewardRedemption r where r.redeemedAt >= :t", Instant.class)
                .setParameter("t", from).getResultList()) {
            redemptions.merge(day(t), 1L, Long::sum);
        }
        List<DayPoint> points = new ArrayList<>();
        for (LocalDate d = first; !d.isAfter(today); d = d.plusDays(1)) {
            points.add(new DayPoint(d, signups.getOrDefault(d, 0L), runs.getOrDefault(d, 0L),
                    active.getOrDefault(d, Set.of()).size(), redemptions.getOrDefault(d, 0L)));
        }
        return points;
    }

    /** Wöchentliche Kohorten: Anteil der Benutzer mit mindestens einem Durchlauf in Woche n nach Registrierung. */
    public List<Cohort> retention(int weeks) {
        weeks = Math.max(2, Math.min(weeks, 26));
        LocalDate thisWeek = LocalDate.now(ZONE).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate firstWeek = thisWeek.minusWeeks(weeks - 1L);
        Instant from = firstWeek.atStartOfDay(ZONE).toInstant();

        Map<Integer, LocalDate> cohortOf = new HashMap<>();
        Map<LocalDate, Integer> sizes = new TreeMap<>();
        for (Object[] row : em.createQuery("select u.id, u.createdAt from User u where u.createdAt >= :t", Object[].class)
                .setParameter("t", from).getResultList()) {
            LocalDate week = day((Instant) row[1]).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            cohortOf.put((Integer) row[0], week);
            sizes.merge(week, 1, Integer::sum);
        }
        Map<LocalDate, Map<Integer, Set<Integer>>> activeByOffset = new HashMap<>();
        for (Object[] row : em.createQuery("select r.user.id, r.finishedAt from RoutineRun r where r.finishedAt >= :t", Object[].class)
                .setParameter("t", from).getResultList()) {
            LocalDate cohort = cohortOf.get((Integer) row[0]);
            if (cohort == null) {
                continue;
            }
            LocalDate runWeek = day((Instant) row[1]).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            int offset = (int) ChronoUnit.WEEKS.between(cohort, runWeek);
            if (offset < 0) {
                continue;
            }
            activeByOffset.computeIfAbsent(cohort, k -> new HashMap<>())
                    .computeIfAbsent(offset, k -> new HashSet<>()).add((Integer) row[0]);
        }
        List<Cohort> result = new ArrayList<>();
        for (LocalDate week = firstWeek; !week.isAfter(thisWeek); week = week.plusWeeks(1)) {
            int size = sizes.getOrDefault(week, 0);
            int maxOffset = (int) ChronoUnit.WEEKS.between(week, thisWeek);
            List<Double> values = new ArrayList<>();
            for (int o = 0; o <= maxOffset; o++) {
                int activeCount = activeByOffset.getOrDefault(week, Map.of()).getOrDefault(o, Set.of()).size();
                values.add(size == 0 ? 0 : round((double) activeCount / size));
            }
            result.add(new Cohort(week, size, values));
        }
        return result;
    }

    public Usage usage() {
        Instant from = Instant.now().minus(90, ChronoUnit.DAYS);
        long[] byHour = new long[24];
        long[] byWeekday = new long[7];
        for (Instant t : em.createQuery("select r.finishedAt from RoutineRun r where r.finishedAt >= :t", Instant.class)
                .setParameter("t", from).getResultList()) {
            ZonedDateTime z = t.atZone(ZONE);
            byHour[z.getHour()]++;
            byWeekday[z.getDayOfWeek().getValue() - 1]++;
        }

        long users = count("select count(u) from User u");
        Map<Integer, Long> perUser = new HashMap<>();
        for (Object[] row : em.createQuery("select r.user.id, count(r) from Routine r group by r.user.id", Object[].class)
                .getResultList()) {
            perUser.put((Integer) row[0], ((Number) row[1]).longValue());
        }
        Map<String, Long> buckets = new LinkedHashMap<>();
        for (String b : List.of("0", "1", "2-3", "4-6", "7+")) {
            buckets.put(b, 0L);
        }
        buckets.put("0", Math.max(0, users - perUser.size()));
        for (long n : perUser.values()) {
            String b = n == 1 ? "1" : n <= 3 ? "2-3" : n <= 6 ? "4-6" : "7+";
            buckets.merge(b, 1L, Long::sum);
        }

        Map<String, Double> adoption = new LinkedHashMap<>();
        adoption.put("Mind. eine Routine", share(perUser.size(), users));
        adoption.put("Durchlauf abgeschlossen", share(count("select count(distinct r.user.id) from RoutineRun r"), users));
        adoption.put("Erinnerungen", share(count("select count(distinct r.user.id) from Routine r where r.reminderEnabled = true"), users));
        adoption.put("Feste Wochentage", share(count("select count(distinct r.user.id) from Routine r where r.scheduleDays > 0"), users));
        adoption.put("Fotos bei Schritten", share(count("select count(distinct a.routine.user.id) from Activity a where a.imageName is not null"), users));
        adoption.put("Eigene Töne", share(count("select count(distinct a.routine.user.id) from Activity a where a.cueSound is not null or a.endSound is not null"), users));
        adoption.put("Belohnungen angelegt", share(count("select count(distinct r.user.id) from Reward r"), users));
        adoption.put("Belohnung eingelöst", share(count("select count(distinct r.user.id) from RewardRedemption r"), users));
        adoption.put("Push aktiviert", share(count("select count(distinct d.user.id) from DeviceToken d"), users));

        long routines = count("select count(r) from Routine r");
        long activities = count("select count(a) from Activity a");
        Double avgDuration = em.createQuery("select avg(a.duration) from Activity a", Double.class).getSingleResult();

        List<Map<String, Object>> names = new ArrayList<>();
        Map<String, Long> nameCounts = new HashMap<>();
        for (String name : em.createQuery("select r.name from Routine r", String.class).getResultList()) {
            if (name != null && !name.isBlank()) {
                nameCounts.merge(name.trim().toLowerCase(Locale.GERMAN), 1L, Long::sum);
            }
        }
        nameCounts.entrySet().stream()
                .filter(e -> e.getValue() >= 2)
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(15)
                .forEach(e -> names.add(Map.of("name", e.getKey(), "count", e.getValue())));

        return new Usage(byHour, byWeekday, buckets, adoption,
                routines == 0 ? 0 : round((double) activities / routines),
                avgDuration == null ? 0 : round(avgDuration),
                names);
    }

    private static double share(long part, long whole) {
        return whole == 0 ? 0 : round((double) part / whole);
    }

    private static double round(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }

    private static LocalDate day(Instant t) {
        return t.atZone(ZONE).toLocalDate();
    }
}
