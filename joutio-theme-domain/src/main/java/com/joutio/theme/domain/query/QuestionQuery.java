package com.joutio.theme.domain.query;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.microservice.core.infrastructure.in.api.request.SearchRequest;
import com.joutio.theme.domain.model.QuestionAdminFilter;
import com.joutio.theme.domain.model.QuestionAdminSort;
import com.joutio.theme.domain.model.QuestionDifficulty;

import java.util.List;
import java.util.Set;

public interface QuestionQuery {

    record QuestionSearchQuery(SearchRequest request) implements QuestionQuery {
    }

    /**
     * Query pour récupérer une question par son ID
     */
    record GetQuestionByIdQuery(
            String questionId
    ) {
    }

    /**
     * Query pour récupérer toutes les questions d'un thème (seed, réparation)
     */
    record GetQuestionsByTopicIdQuery(
            String topicId
    ) {
    }

    /**
     * Catalogue admin filtré (tous statuts, flags de modération, texte) : {@link
     * com.joutio.theme.domain.model.QuestionEditorPage}, compteurs de signalements compris.
     */
    record GetQuestionAdminPageQuery(
            QuestionAdminFilter filter,
            QuestionAdminSort sort,
            int page,
            int size
    ) {
    }

    /** Détail admin : {@link com.joutio.theme.domain.model.AdminQuestionDetailResponse}. */
    record GetQuestionAdminDetailQuery(String questionId) {
    }

    /**
     * Query pour récupérer des questions aléatoires approuvées pour un duel, disponibles dans
     * **toutes** les langues demandées (sélection stricte).
     * <p>
     * {@code difficulties} et {@code excludeQuestionIds} sont des <b>préférences de tri</b>, pas
     * des filtres (best-effort) : les questions jamais jouées passent avant les déjà-jouées, la
     * difficulté cible avant les difficultés inconnues, elles-mêmes avant les autres — aléatoire
     * à chaque rang. Le résultat peut donc contenir des questions déjà jouées ou d'une autre
     * difficulté si le thème n'en fournit pas assez.
     */
    record GetRandomApprovedQuestionsQuery(
            String topicId,
            int count,
            Set<Language> languages,
            Set<QuestionDifficulty> difficulties,
            Set<String> excludeQuestionIds
    ) {
    }

    /**
     * Query de comptage des questions approuvées disponibles dans toutes les langues demandées
     * (garde matchmaking/défi).
     */
    record CountApprovedQuestionsByTopicAndLanguagesQuery(
            String topicId,
            Set<Language> languages
    ) {
    }

    /**
     * Couverture linguistique d'un thème : pour chaque combinaison non vide des langues supportées,
     * le nombre de questions approuvées présentes dans <b>toutes</b> les langues de la combinaison.
     * Préparée par la façade (création d'un ticket d'appariement) et portée par l'événement de
     * démarrage — la saga d'appariement compare localement, sans query bloquante.
     */
    record GetTopicLanguageCoverageQuery(
            String topicId
    ) {
    }

    /**
     * Les questions de l'atelier d'un sujet ({@code List<QuestionEditorResponse>}, de la plus récente à la plus
     * ancienne) : toutes pour un gestionnaire, les siennes pour un rédacteur, refusé hors de l'équipe.
     */
    record GetTopicQuestionsQuery(String topicId, com.joutio.theme.domain.model.Requester viewer)
            implements QuestionQuery {
    }
}
