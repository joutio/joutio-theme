package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.application.port.out.QuestionAnswerRecordPort;
import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.PlayerIdentifier;
import com.joutio.theme.domain.identifier.QuestionIdentifier;
import com.joutio.theme.infrastructure.out.persistence.entity.QuestionAnswerRecordJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.entity.QuestionAnswerRecordKey;
import com.joutio.theme.infrastructure.out.persistence.repository.QuestionAnswerRecordJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
@SecondaryAdapter
public class QuestionAnswerRecordAdapter implements QuestionAnswerRecordPort {

    private final QuestionAnswerRecordJpaRepository records;

    public QuestionAnswerRecordAdapter(QuestionAnswerRecordJpaRepository records) {
        this.records = records;
    }

    @Override
    @Transactional
    public boolean record(GameIdentifier gameId, String round, PlayerIdentifier playerId, QuestionIdentifier questionId,
                          boolean correct) {
        QuestionAnswerRecordKey key = new QuestionAnswerRecordKey(gameId.value(), round, playerId.value());
        if (records.existsById(key)) {
            return false;
        }
        QuestionAnswerRecordJpaEntity entity = new QuestionAnswerRecordJpaEntity();
        entity.setId(key);
        entity.setQuestionId(questionId.value());
        entity.setCorrect(correct);
        entity.setAnsweredAt(Instant.now());
        records.save(entity);
        return true;
    }
}
