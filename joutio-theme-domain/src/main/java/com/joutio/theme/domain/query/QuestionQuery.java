package com.joutio.theme.domain.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionDifficulty;
import com.joutio.theme.domain.model.Requester;

import java.util.Set;

/** Les lectures des questions. */
public sealed interface QuestionQuery {

    /** La question ({@link Question}), {@code null} si elle n'existe pas. */
    record GetQuestionQuery(QuestionIdentifier questionId) implements QuestionQuery {
    }

    /** Toutes les questions d'un sujet ({@code List<Question>}) : seed et réparation. */
    record GetQuestionsByTopicQuery(TopicIdentifier topicId) implements QuestionQuery {
    }

    /**
     * Questions approuvées tirées pour un duel ({@code List<Question>}), présentes dans toutes les langues demandées.
     * {@code difficulties} et {@code excludedQuestionIds} sont des préférences d'ordre : jamais jouée, puis difficulté
     * cible, puis inconnue, puis le reste, au hasard à chaque rang.
     */
    record GetRandomApprovedQuestionsQuery(
            TopicIdentifier topicId,
            int count,
            Set<Language> languages,
            Set<QuestionDifficulty> difficulties,
            Set<QuestionIdentifier> excludedQuestionIds) implements QuestionQuery {
    }

    /**
     * Couverture linguistique d'un sujet ({@code List<QuestionLanguageCoverage>}) : pour chaque combinaison non vide
     * des langues, les questions approuvées présentes dans toutes.
     */
    record GetTopicLanguageCoverageQuery(TopicIdentifier topicId) implements QuestionQuery {
    }

    /**
     * Les questions de l'atelier d'un sujet ({@code List<EditorQuestion>}, de la plus récente) : toutes pour un
     * gestionnaire, les siennes pour un rédacteur, refusé hors de l'équipe.
     */
    record GetEditorQuestionsQuery(TopicIdentifier topicId, Requester viewer) implements QuestionQuery {
    }

    /**
     * Les questions de la console ({@code SearchResponse<EditorQuestion>}). Filtres : {@code text} (sans accents ni
     * casse), {@code topicId}, {@code status}, {@code difficulty}, {@code openReports}, {@code totalReports} ; tris :
     * {@code updatedAt} (défaut, décroissant), {@code lastReportedAt}, {@code openReports}.
     */
    record SearchEditorQuestionsQuery(SearchRequest request) implements QuestionQuery {
    }

    /** Une question et tous ses signalements, signalants compris ({@link StaffQuestionDetail}) : console. */
    record GetStaffQuestionDetailQuery(QuestionIdentifier questionId) implements QuestionQuery {
    }
}
