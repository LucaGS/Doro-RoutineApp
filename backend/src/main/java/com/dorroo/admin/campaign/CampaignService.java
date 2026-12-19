package com.dorroo.admin.campaign;

import com.dorroo.admin.audit.AdminAuditService;
import com.dorroo.common.InvalidRequestException;
import com.dorroo.push.PushService;
import com.dorroo.user.User;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class CampaignService {
    public enum Segment {
        ALL("Alle mit Push"),
        FREE("Kostenlos"),
        PREMIUM("Premium"),
        NEW_7D("Neu (letzte 7 Tage)"),
        INACTIVE_7D("Inaktiv seit 7 Tagen"),
        INACTIVE_30D("Inaktiv seit 30 Tagen"),
        NO_ROUTINE("Noch keine Routine");

        public final String label;

        Segment(String label) {
            this.label = label;
        }
    }

    public record SegmentView(String key, String label, long users) {
    }

    public record CampaignRequest(String title, String body, Segment segment, Boolean dryRun) {
    }

    public record CampaignResult(boolean dryRun, int users, int devices, int sent, int failed, PushCampaign campaign) {
    }

    private final EntityManager em;
    private final PushService pushService;
    private final PushCampaignRepository repository;
    private final AdminAuditService auditService;

    public List<SegmentView> segments() {
        return Arrays.stream(Segment.values()).map(s -> new SegmentView(s.name(), s.label, audience(s).size())).toList();
    }

    public List<PushCampaign> list() {
        return repository.findTop100ByOrderByCreatedAtDesc();
    }

    /** Benutzer mit mindestens einem Push-Gerät, nicht gesperrt, im Segment. */
    List<User> audience(Segment segment) {
        Instant now = Instant.now();
        List<User> users = em.createQuery("select distinct d.user from DeviceToken d where d.user.disabled is null or d.user.disabled = false",
                User.class).getResultList();
        Set<Integer> activeRecent = new HashSet<>();
        if (segment == Segment.INACTIVE_7D || segment == Segment.INACTIVE_30D) {
            Instant since = now.minus(Duration.ofDays(segment == Segment.INACTIVE_7D ? 7 : 30));
            activeRecent.addAll(em.createQuery("select distinct r.user.id from RoutineRun r where r.finishedAt >= :t", Integer.class)
                    .setParameter("t", since).getResultList());
            users = users.stream().filter(u -> !activeRecent.contains(u.getId())
                    && (u.getLastSeenAt() == null || u.getLastSeenAt().isBefore(since))).toList();
        }
        Set<Integer> withRoutine = segment == Segment.NO_ROUTINE
                ? new HashSet<>(em.createQuery("select distinct r.user.id from Routine r", Integer.class).getResultList())
                : Set.of();
        return users.stream().filter(u -> switch (segment) {
            case ALL, INACTIVE_7D, INACTIVE_30D -> true;
            case FREE -> !u.isPremiumActive();
            case PREMIUM -> u.isPremiumActive();
            case NEW_7D -> u.getCreatedAt() != null && u.getCreatedAt().isAfter(now.minus(Duration.ofDays(7)));
            case NO_ROUTINE -> !withRoutine.contains(u.getId());
        }).toList();
    }

    public CampaignResult send(CampaignRequest request) {
        if (request.segment() == null) {
            throw new InvalidRequestException("Zielgruppe fehlt");
        }
        String title = request.title() == null ? "" : request.title().trim();
        String body = request.body() == null ? "" : request.body().trim();
        if (title.isEmpty() || title.length() > 100 || body.isEmpty() || body.length() > 500) {
            throw new InvalidRequestException("Titel (max. 100) und Text (max. 500) angeben");
        }
        List<User> users = audience(request.segment());
        if (Boolean.TRUE.equals(request.dryRun())) {
            return new CampaignResult(true, users.size(), 0, 0, 0, null);
        }
        int devices = 0;
        int sent = 0;
        int failed = 0;
        for (User user : users) {
            PushService.Result result = pushService.sendToUser(user, title, body, Map.of("kind", "campaign"));
            devices += result.devices();
            sent += result.sent();
            failed += result.errors().size();
        }
        PushCampaign campaign = repository.save(PushCampaign.builder()
                .title(title).body(body).segment(request.segment().name())
                .users(users.size()).devices(devices).sent(sent).failed(failed)
                .createdAt(Instant.now()).build());
        auditService.record("campaign.send", null, title + " → " + request.segment() + " (" + sent + " zugestellt)");
        return new CampaignResult(false, users.size(), devices, sent, failed, campaign);
    }
}
