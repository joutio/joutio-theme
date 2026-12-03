package com.joutio.theme.domain.port.out;

import com.joutio.theme.domain.model.TopicPopularity;

import java.util.Collection;
import java.util.Map;
import java.util.Optional;

/** Port sortant - la popularité des sujets, read model de {@code TopicPopularityAggregate}. */
public interface TopicPopularityRepositoryPort {

    void save(TopicPopularity popularity);

    Optional<TopicPopularity> findById(String topicId);

    /** La popularité de chaque sujet demandé qui en a une, par sujet. */
    Map<String, TopicPopularity> findAllById(Collection<String> topicIds);
}
