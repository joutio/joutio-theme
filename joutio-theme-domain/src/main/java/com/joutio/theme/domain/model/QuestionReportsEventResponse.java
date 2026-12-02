package com.joutio.theme.domain.model;

/** Événements de la file des signalements d'un sujet, versionnés par le compteur de la file. */
public sealed interface QuestionReportsEventResponse {

    /** Une question entre dans la file, ou son entrée change (signalement, résolution partielle, édition). */
    record Upserted(ReportedQuestionResponse question) implements QuestionReportsEventResponse {
    }

    /** Une question sort de la file : plus aucun signalement ouvert. */
    record Removed(String questionId) implements QuestionReportsEventResponse {
    }
}
