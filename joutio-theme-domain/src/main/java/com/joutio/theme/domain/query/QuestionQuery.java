package com.joutio.theme.domain.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.QuestionDifficulty;

import java.util.Set;

/** Les lectures des questions. */
public sealed interface QuestionQuery {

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
     * Les questions de l'atelier d'un sujet vues par le lecteur ({@code SearchResponse<WorkshopQuestion>}) : toutes
     * pour un gestionnaire, les siennes pour un rédacteur, refusé hors de l'équipe. Saisie libre dans les énoncés ;
     * filtres {@code status}, {@code translated} (contenu anglais) ; tris {@code createdAt} (défaut, décroissant),
     * {@code openReports}, {@code textFr} (énoncé français normalisé).
     */
    record GetEditorQuestionsQuery(TopicIdentifier topicId, PlayerIdentifier viewerId, SearchRequest request)
            implements QuestionQuery {
    }

    /** Une question de l'atelier vue par le lecteur ({@link WorkshopQuestion}) ; refusée s'il ne la voit pas. */
    record GetEditorQuestionQuery(QuestionIdentifier questionId, PlayerIdentifier viewerId) implements QuestionQuery {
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
