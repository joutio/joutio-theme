package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.domain.model.ModerationNote;
import org.jspecify.annotations.Nullable;

/** Un mot de la modération et sa colonne, nulle sans mot. */
final class ModerationNoteMapping {

    private ModerationNoteMapping() {
    }

    static @Nullable String toColumn(@Nullable ModerationNote note) {
        if (note == null) {
            return null;
        }
        return note.value();
    }

    static @Nullable ModerationNote toNote(@Nullable String column) {
        if (column == null) {
            return null;
        }
        return new ModerationNote(column);
    }
}
