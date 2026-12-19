package com.dorroo.admin.user;

import java.time.Instant;
import java.util.List;

/** Baut den CSV-Export der Benutzerliste (Semikolon getrennt, mit BOM für Excel). */
final class UserCsvExport {
    private static final String HEADER =
            "id;vorname;nachname;email;registriert;zuletzt_aktiv;plan;premium_bis;gesperrt;routinen;durchlaeufe;letzter_durchlauf;geraete\n";

    private UserCsvExport() {
    }

    static String toCsv(List<AdminUserService.UserSummary> users) {
        StringBuilder csv = new StringBuilder("\uFEFF").append(HEADER);
        for (var u : users) {
            csv.append(String.join(";", String.valueOf(u.id()), csvCell(u.firstname()), csvCell(u.lastname()),
                    csvCell(u.email()), str(u.createdAt()), str(u.lastSeenAt()), u.premiumActive() ? "PREMIUM" : "FREE",
                    str(u.premiumUntil()), u.blocked() ? "ja" : "nein", String.valueOf(u.routines()),
                    String.valueOf(u.runs()), str(u.lastRunAt()), String.valueOf(u.devices()))).append('\n');
        }
        return csv.toString();
    }

    private static String str(Instant t) {
        return t == null ? "" : t.toString();
    }

    /** Schützt vor Formel-Injection in Excel und maskiert Anführungszeichen. */
    static String csvCell(String value) {
        if (value == null) {
            return "";
        }
        String v = value;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }
}
