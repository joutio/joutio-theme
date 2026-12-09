package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

/**
 * Le contenu d'une question dans une langue : énoncé, réponses A à D et description de l'image ({@code null} sans
 * image ou non renseignée). La bonne réponse et l'image sont partagées entre les langues.
 */
public record QuestionContent(
        Language language,
        QuestionText text,
        QuestionAnswers answers,
        @Nullable ImageAlt imageAlt) implements ValueObject {
}
