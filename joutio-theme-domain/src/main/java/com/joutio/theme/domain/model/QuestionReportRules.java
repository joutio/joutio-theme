package com.joutio.theme.domain.model;

import java.time.Duration;
import java.time.Instant;

/**
 * Règles de la suspension automatique d'une question signalée.
 */
public interface QuestionReportRules {

    /**
     * Début de la fenêtre de comptage : on ne compte pas les signalements antérieurs à la
     * dernière réactivation/restauration, sinon une question réactivée serait immédiatement
     * re-suspendue par d'anciens signalements encore ouverts.
     */
    static Instant windowStart(Instant now, Duration window, Instant reinstatedAt, Instant restoredAt) {
        Instant start = now.minus(window);
        if (reinstatedAt != null && reinstatedAt.isAfter(start)) {
            start = reinstatedAt;
        }
        if (restoredAt != null && restoredAt.isAfter(start)) {
            start = restoredAt;
        }
        return start;
    }

    static boolean shouldSuspend(int distinctReporters, int threshold) {
        return threshold > 0 && distinctReporters >= threshold;
    }
}
