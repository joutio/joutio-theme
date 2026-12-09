package com.joutio.theme.application.service;

import com.joutio.microservice.core.domain.model.i18n.Language;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.model.PlayableQuestions;
import com.joutio.theme.domain.model.QuestionStatus;
import com.joutio.theme.domain.port.out.QuestionRepositoryPort;
import com.joutio.theme.domain.query.Question;
import org.jmolecules.ddd.annotation.Service;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.Map;

/** Compte les questions jouables d'un sujet : les approuvées de sa langue la mieux fournie. */
@Service
@Component
public class PlayableQuestionsCounter {

    private final QuestionRepositoryPort questions;

    public PlayableQuestionsCounter(QuestionRepositoryPort questions) {
        this.questions = questions;
    }

    public PlayableQuestions count(TopicIdentifier topicId) {
        Map<Language, Integer> perLanguage = new EnumMap<>(Language.class);
        for (Question question : questions.findByTopicAndStatus(topicId, QuestionStatus.APPROVED)) {
            for (Language language : question.contents().languages()) {
                perLanguage.merge(language, 1, Integer::sum);
            }
        }
        int best = 0;
        for (int count : perLanguage.values()) {
            best = Math.max(best, count);
        }
        return new PlayableQuestions(best);
    }
}
