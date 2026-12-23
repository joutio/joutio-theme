package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.application.port.out.QuestionAnswerStatsRepositoryPort;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.model.QuestionAnswerStats;
import com.joutio.theme.infrastructure.out.persistence.entity.QuestionAnswerStatsJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.QuestionAnswerStatsJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Component
@SecondaryAdapter
public class QuestionAnswerStatsRepositoryAdapter implements QuestionAnswerStatsRepositoryPort {

    private final QuestionAnswerStatsJpaRepository stats;

    public QuestionAnswerStatsRepositoryAdapter(QuestionAnswerStatsJpaRepository stats) {
        this.stats = stats;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<QuestionAnswerStats> findById(QuestionIdentifier questionId) {
        return stats.findById(questionId.value()).map(entity -> new QuestionAnswerStats(
                questionId,
                entity.getAnswerCount(),
                entity.getCorrectCount()));
    }

    @Override
    @Transactional
    public void save(QuestionAnswerStats answers) {
        QuestionAnswerStatsJpaEntity entity = new QuestionAnswerStatsJpaEntity();
        entity.setQuestionId(answers.questionId().value());
        entity.setAnswerCount(answers.answerCount());
        entity.setCorrectCount(answers.correctCount());
        stats.save(entity);
    }
}
