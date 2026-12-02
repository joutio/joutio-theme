package com.joutio.theme.domain.model;

import java.time.Duration;

public interface TopicRules {
     int MIN_QUESTIONS_TO_PUBLISH = 7;

     int MAX_NAME_LENGTH = 255;
     int MAX_DESCRIPTION_LENGTH = 500;
     int MAX_IMAGE_URL_LENGTH = 1024;
     int MAX_BANNER_URL_LENGTH = 1024;
     int MAX_PICTOGRAM_URL_LENGTH = 1024;

     /** Fenêtre des parties récentes du tri {@link TopicSort#TRENDING}. */
     Duration TRENDING_WINDOW = Duration.ofHours(24);
}
