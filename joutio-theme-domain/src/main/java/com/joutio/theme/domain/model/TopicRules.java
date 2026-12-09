package com.joutio.theme.domain.model;

import java.time.Duration;

/** Les constantes du catalogue des sujets. */
public interface TopicRules {

    /** Fenêtre des parties récentes des sujets « En ce moment ». */
    Duration TRENDING_WINDOW = Duration.ofHours(24);
}
