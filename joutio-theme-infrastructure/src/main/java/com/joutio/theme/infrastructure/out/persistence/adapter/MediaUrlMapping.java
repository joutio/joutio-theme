package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.domain.model.MediaUrl;
import org.jspecify.annotations.Nullable;

/** Une adresse d'image et sa colonne, nulle sans image. */
final class MediaUrlMapping {

    private MediaUrlMapping() {
    }

    static @Nullable String toColumn(@Nullable MediaUrl url) {
        if (url == null) {
            return null;
        }
        return url.value();
    }

    static @Nullable MediaUrl toMediaUrl(@Nullable String column) {
        if (column == null) {
            return null;
        }
        return new MediaUrl(column);
    }
}
