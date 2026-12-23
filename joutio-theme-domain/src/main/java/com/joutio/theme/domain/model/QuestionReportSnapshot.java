package com.joutio.theme.domain.model;

import com.joutio.microservice.core.domain.model.i18n.Language;
import org.jmolecules.ddd.types.ValueObject;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * La question telle que le joueur l'a jouée au moment du signalement, préparée par le BFF depuis la partie : ses
 * contenus localisés, sa bonne réponse et son image.
 */
public record QuestionReportSnapshot(
        QuestionContents contents,
        QuestionChoice correctAnswer,
        @Nullable MediaUrl imageUrl) implements ValueObject {

    /**
     * La question signalée n'est plus celle d'aujourd'hui : énoncé ou réponses dans la langue du signalement (repli
     * sur le français), bonne réponse ou image. Une langue signalée retirée depuis compte comme un changement.
     */
    public boolean differsFrom(QuestionContents current,
                               QuestionChoice currentAnswer,
                               @Nullable MediaUrl currentImage,
                               Language language) {
        if (correctAnswer != currentAnswer || !Objects.equals(imageUrl, currentImage)) {
            return true;
        }
        QuestionContent reported = contents.in(language);
        if (reported == null) {
            reported = contents.in(Language.FR);
        }
        if (reported == null) {
            return false;
        }
        QuestionContent now = current.in(reported.language());
        if (now == null) {
            return true;
        }
        return !now.text().equals(reported.text()) || !now.answers().equals(reported.answers());
    }
}
