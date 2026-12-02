package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jspecify.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Modification d'une question ({@code EditQuestionCommand}) : un champ {@code null} reste inchangé.
 *
 * @param contents      par langue, ce qui change de son contenu ; une langue absente de la question est ajoutée, et
 *                      doit alors porter texte et réponses
 * @param correctAnswer bonne réponse, partagée entre les langues
 * @param imageUrl      illustration ; une chaîne vide l'efface
 */
public record QuestionPatch(
        @Nullable Map<Language, Content> contents,
        @Nullable QuestionChoice correctAnswer,
        @Nullable String imageUrl) {

    /**
     * Ce qui change du contenu d'une langue.
     *
     * @param imageAlt description de l'image ; une chaîne vide l'efface
     */
    public record Content(@Nullable String text, @Nullable Map<QuestionChoice, String> answers,
                          @Nullable String imageAlt) {

        /** Le contenu entier d'une langue, en correctif. */
        public static Content of(QuestionContent content) {
            return new Content(content.text(), content.answers(), content.imageAlt());
        }
    }

    /** Contenus après modification ; une langue nouvelle sans texte ou réponses reste incomplète (refusée). */
    public Map<Language, QuestionContent> applyTo(Map<Language, QuestionContent> current) {
        Map<Language, QuestionContent> next = new EnumMap<>(Language.class);
        next.putAll(current);
        if (contents != null) {
            contents.forEach((language, patch) -> {
                QuestionContent before = current.get(language);
                String imageAlt = patch.imageAlt() == null
                        ? before == null ? null : before.imageAlt()
                        : patch.imageAlt().isBlank() ? null : patch.imageAlt();
                next.put(language, new QuestionContent(language,
                        patch.text() != null ? patch.text() : before == null ? null : before.text(),
                        patch.answers() != null ? patch.answers() : before == null ? null : before.answers(),
                        imageAlt));
            });
        }
        return next;
    }
}
