package com.joutio.theme.infrastructure.config.seed;

import com.joutio.theme.domain.model.MediaUrl;
import com.joutio.theme.domain.model.TopicCategory;
import com.joutio.theme.domain.model.TopicDescription;
import com.joutio.theme.domain.model.TopicNames;
import com.joutio.theme.domain.model.TopicTitles;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Définition validée d'un thème issu d'un fichier de seed YAML ; la description est française, les titres
 * personnalisés peuvent manquer ({@link TopicTitles#NONE}, repli client).
 */
public record TopicSeedDefinition(
        String topicId,
        TopicNames names,
        @Nullable TopicDescription description,
        TopicCategory category,
        @Nullable MediaUrl bannerUrl,
        @Nullable MediaUrl pictogramUrl,
        TopicTitles titles,
        List<QuestionSeedDefinition> questions) {

    /** Le nom français, pour les journaux. */
    public String displayName() {
        return names.french().value();
    }
}
