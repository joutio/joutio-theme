package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.domain.identifier.GameIdentifier;
import com.joutio.theme.domain.identifier.TopicIdentifier;
import com.joutio.theme.domain.port.out.TopicPlayedGameRepositoryPort;
import com.joutio.theme.infrastructure.out.persistence.entity.TopicPlayedGameJpaEntity;
import com.joutio.theme.infrastructure.out.persistence.repository.TopicPlayedGameJpaRepository;
import org.jmolecules.architecture.hexagonal.SecondaryAdapter;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

@Component
@SecondaryAdapter
public class TopicPlayedGameRepositoryAdapter implements TopicPlayedGameRepositoryPort {

    private final TopicPlayedGameJpaRepository games;

    public TopicPlayedGameRepositoryAdapter(TopicPlayedGameJpaRepository games) {
        this.games = games;
    }

    @Override
    @Transactional
    public boolean record(GameIdentifier gameId, TopicIdentifier topicId, Instant playedAt) {
        if (games.existsById(gameId.value())) {
            return false;
        }
        TopicPlayedGameJpaEntity entity = new TopicPlayedGameJpaEntity();
        entity.setGameId(gameId.value());
        entity.setTopicId(topicId.value());
        entity.setPlayedAt(playedAt);
        games.save(entity);
        return true;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<TopicIdentifier, Long> countPlayedSince(Instant since) {
        Map<TopicIdentifier, Long> counts = new HashMap<>();
        for (TopicPlayedGameJpaEntity game : games.findByPlayedAtGreaterThanEqual(since)) {
            counts.merge(new TopicIdentifier(game.getTopicId()), 1L, Long::sum);
        }
        return counts;
    }

    @Override
    @Transactional(readOnly = true)
    public int countByTopic(TopicIdentifier topicId) {
        return games.countByTopicId(topicId.value());
    }

    @Override
    @Transactional
    public void deleteAll() {
        games.deleteAllInBatch();
    }
}
