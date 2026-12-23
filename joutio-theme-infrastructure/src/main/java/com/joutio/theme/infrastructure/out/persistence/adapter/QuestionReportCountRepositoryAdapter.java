package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.application.port.out.QuestionReportCountRepositoryPort;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.query.QuestionReportCount;
import com.joutio.theme.infrastructure.out.persistence.entity.QuestionReportCountJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.QuestionReportCountJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@SecondaryAdapter
public class QuestionReportCountRepositoryAdapter implements QuestionReportCountRepositoryPort {

    private final QuestionReportCountJpaRepository counts;

    public QuestionReportCountRepositoryAdapter(QuestionReportCountJpaRepository counts) {
        this.counts = counts;
    }

    @Override
    @Transactional
    public void save(QuestionReportCount count) {
        QuestionReportCountJpaEntity entity = counts.findById(count.questionId().value())
                .orElseGet(QuestionReportCountJpaEntity::new);
        entity.setQuestionId(count.questionId().value());
        entity.setTopicId(count.topicId().value());
        entity.setOpenReports(count.openReports());
        entity.setTotalReports(count.totalReports());
        entity.setLastReportedAt(count.lastReportedAt());
        counts.save(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<QuestionReportCount> find(QuestionIdentifier questionId) {
        return counts.findById(questionId.value()).map(QuestionReportCountRepositoryAdapter::toCount);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<QuestionIdentifier, QuestionReportCount> findAll(Collection<QuestionIdentifier> questionIds) {
        List<String> ids = new ArrayList<>();
        for (QuestionIdentifier questionId : questionIds) {
            ids.add(questionId.value());
        }
        Map<QuestionIdentifier, QuestionReportCount> result = new HashMap<>();
        for (QuestionReportCountJpaEntity entity : counts.findByQuestionIdIn(ids)) {
            QuestionReportCount count = toCount(entity);
            result.put(count.questionId(), count);
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public List<QuestionReportCount> findOpenByTopic(TopicIdentifier topicId, int limit) {
        List<QuestionReportCount> result = new ArrayList<>();
        List<QuestionReportCountJpaEntity> open = counts.findByTopicIdAndOpenReportsGreaterThanOrderByLastReportedAtDesc(
                topicId.value(),
                0,
                Limit.of(limit));
        for (QuestionReportCountJpaEntity entity : open) {
            result.add(toCount(entity));
        }
        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public int countOpenByTopic(TopicIdentifier topicId) {
        return counts.countByTopicIdAndOpenReportsGreaterThan(topicId.value(), 0);
    }

    @Override
    @Transactional(readOnly = true)
    public long countOpen() {
        return counts.countByOpenReportsGreaterThan(0);
    }

    @Override
    @Transactional
    public void delete(QuestionIdentifier questionId) {
        counts.deleteById(questionId.value());
    }

    private static QuestionReportCount toCount(QuestionReportCountJpaEntity entity) {
        return new QuestionReportCount(
                new QuestionIdentifier(entity.getQuestionId()),
                new TopicIdentifier(entity.getTopicId()),
                entity.getOpenReports(),
                entity.getTotalReports(),
                entity.getLastReportedAt());
    }
}
