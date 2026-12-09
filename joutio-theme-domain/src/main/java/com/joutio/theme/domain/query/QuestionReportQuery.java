package com.joutio.theme.domain.query;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.QuestionReportIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;

/** Les lectures des signalements de questions. */
public sealed interface QuestionReportQuery {

    /** Le signalement ({@link QuestionReport}), {@code null} s'il n'existe pas. */
    record GetQuestionReportQuery(QuestionReportIdentifier reportId) implements QuestionReportQuery {
    }

    /** Compteurs globaux de modération ({@link QuestionReportStats}) : console. */
    record GetQuestionReportStatsQuery() implements QuestionReportQuery {
    }

    /**
     * Les questions signalées d'un sujet ({@code List<ReportedQuestion>}), la plus récemment signalée d'abord, lues
     * une fois. Réservée au créateur et aux administrateurs du sujet.
     */
    record GetReportedQuestionsQuery(PlayerIdentifier viewerId, TopicIdentifier topicId)
            implements QuestionReportQuery {
    }

    /**
     * Le fil des signalements d'une question ({@link QuestionReportThread}) pour un lecteur, clé
     * {@code lecteur:question}, puis ses faits. Réservée au créateur et aux administrateurs du sujet.
     */
    record GetQuestionReportThreadQuery(String key) implements QuestionReportQuery {

        public static String key(PlayerIdentifier viewerId, QuestionIdentifier questionId) {
            return viewerId.value() + ":" + questionId.value();
        }

        public PlayerIdentifier viewerId() {
            return new PlayerIdentifier(key.substring(0, key.indexOf(':')));
        }

        public QuestionIdentifier questionId() {
            return new QuestionIdentifier(key.substring(key.indexOf(':') + 1));
        }
    }
}
