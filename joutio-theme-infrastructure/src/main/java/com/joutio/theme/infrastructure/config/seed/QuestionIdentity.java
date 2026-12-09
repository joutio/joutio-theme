package com.joutio.theme.infrastructure.config.seed;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.query.Question;
import org.jspecify.annotations.Nullable;

/**
 * Identité stable d'une question de seed : le texte peut être dupliqué dans un thème
 * (questions visuelles, ex. « Quel est ce pays ? »), la paire (texte, image) est en
 * revanche unique par fichier. Sert de clé de réparation à {@code DataSeeder}.
 * <p>Le texte de référence est le contenu français (toujours présent dans le seed).</p>
 * <p>L'image est identifiée par son chemin relatif dans le seed ({@code wikipedia/<categorie>/<fichier>}),
 * jamais par l'URL complète : un changement de {@code app.seed-data.image-base-url} ne doit pas faire
 * recréer la question (doublon approuvé dans le tirage, 2026-11-16).</p>
 */
public record QuestionIdentity(String text, String imageKey) {

    /** Segments de chemin gardés : {@code wikipedia/<categorie>/<fichier>}. */
    private static final int IMAGE_KEY_SEGMENTS = 3;

    public static QuestionIdentity of(QuestionSeedDefinition definition) {
        return of(definition.contents(), definition.imageUrl());
    }

    public static QuestionIdentity of(Question question) {
        return of(question.contents(), question.imageUrl());
    }

    private static QuestionIdentity of(QuestionContents contents, @Nullable MediaUrl imageUrl) {
        QuestionContent french = contents.in(Language.FR);
        String text = null;
        if (french != null) {
            text = french.text().value();
        }
        return new QuestionIdentity(text, imageKey(imageUrl));
    }

    /** Fin du chemin de l'image (au plus trois segments), sans schéma, hôte ni préfixe de bucket. */
    static @Nullable String imageKey(@Nullable MediaUrl imageUrl) {
        if (imageUrl == null) {
            return null;
        }
        String path = imageUrl.value();
        int query = path.indexOf('?');
        if (query >= 0) {
            path = path.substring(0, query);
        }
        String[] segments = path.split("/");
        int from = Math.max(0, segments.length - IMAGE_KEY_SEGMENTS);
        return String.join("/", java.util.Arrays.copyOfRange(segments, from, segments.length));
    }
}
