package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.microservice.core.domain.model.search.TextQuery;
import com.joutio.theme.domain.model.ImageAlt;
import com.joutio.theme.domain.model.QuestionAnswers;
import com.joutio.theme.domain.model.QuestionChoice;
import com.joutio.theme.domain.model.QuestionContent;
import com.joutio.theme.domain.model.QuestionContents;
import com.joutio.theme.domain.model.QuestionReportSnapshot;
import com.joutio.theme.domain.model.QuestionText;
import com.joutio.theme.infrastructure.out.persistence.entity.QuestionContentJson;
import com.joutio.theme.infrastructure.out.persistence.entity.QuestionReportSnapshotJson;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Les contenus de question entre le domaine et leur forme stockée en {@code jsonb}. */
final class QuestionContentMapping {

    private QuestionContentMapping() {
    }

    static List<QuestionContentJson> toJson(QuestionContents contents) {
        List<QuestionContentJson> stored = new ArrayList<>();
        for (QuestionContent content : contents.values().values()) {
            stored.add(toJson(content));
        }
        return stored;
    }

    static QuestionContents toContents(List<QuestionContentJson> stored) {
        List<QuestionContent> contents = new ArrayList<>();
        for (QuestionContentJson content : stored) {
            contents.add(toContent(content));
        }
        return QuestionContents.of(contents);
    }

    static QuestionReportSnapshotJson toJson(QuestionReportSnapshot snapshot) {
        return new QuestionReportSnapshotJson(
                toJson(snapshot.contents()),
                snapshot.correctAnswer().name(),
                MediaUrlMapping.toColumn(snapshot.imageUrl()));
    }

    static QuestionReportSnapshot toSnapshot(QuestionReportSnapshotJson stored) {
        return new QuestionReportSnapshot(
                toContents(stored.contents()),
                QuestionChoice.valueOf(stored.correctAnswer()),
                MediaUrlMapping.toMediaUrl(stored.imageUrl()));
    }

    /** Les énoncés normalisés, séparés par une espace : recherche insensible aux accents et à la casse. */
    static String searchText(QuestionContents contents) {
        List<String> normalized = new ArrayList<>();
        for (QuestionContent content : contents.values().values()) {
            normalized.add(TextQuery.normalize(content.text().value()));
        }
        return String.join(" ", normalized);
    }

    /** L'énoncé français normalisé, clé du tri alphabétique ; vide sans contenu français. */
    static String frenchSortKey(QuestionContents contents) {
        QuestionContent french = contents.in(Language.FR);
        if (french == null) {
            return "";
        }
        return TextQuery.normalize(french.text().value());
    }

    private static QuestionContentJson toJson(QuestionContent content) {
        Map<String, String> answers = new LinkedHashMap<>();
        for (Map.Entry<QuestionChoice, String> answer : new EnumMap<>(content.answers().values()).entrySet()) {
            answers.put(answer.getKey().name(), answer.getValue());
        }
        String imageAlt = null;
        if (content.imageAlt() != null) {
            imageAlt = content.imageAlt().value();
        }
        return new QuestionContentJson(content.language().code(), content.text().value(), answers, imageAlt);
    }

    private static QuestionContent toContent(QuestionContentJson stored) {
        Map<QuestionChoice, String> answers = new EnumMap<>(QuestionChoice.class);
        for (Map.Entry<String, String> answer : stored.answers().entrySet()) {
            answers.put(QuestionChoice.valueOf(answer.getKey()), answer.getValue());
        }
        return new QuestionContent(
                Language.fromCode(stored.language()),
                new QuestionText(stored.text()),
                new QuestionAnswers(answers),
                imageAlt(stored.imageAlt()));
    }

    private static @Nullable ImageAlt imageAlt(@Nullable String value) {
        if (value == null) {
            return null;
        }
        return new ImageAlt(value);
    }
}
