package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.application.port.out.TopicSeedPolicyPort;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicSeedLockJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicSeedLockJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@SecondaryAdapter
public class TopicSeedPolicyAdapter implements TopicSeedPolicyPort {

    private final TopicSeedLockJpaRepository locks;

    public TopicSeedPolicyAdapter(TopicSeedLockJpaRepository locks) {
        this.locks = locks;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isLocked(TopicIdentifier topicId) {
        return locks.existsById(topicId.value());
    }

    @Override
    @Transactional
    public void lock(TopicIdentifier topicId) {
        TopicSeedLockJpaEntity lock = new TopicSeedLockJpaEntity();
        lock.setTopicId(topicId.value());
        locks.save(lock);
    }
}
