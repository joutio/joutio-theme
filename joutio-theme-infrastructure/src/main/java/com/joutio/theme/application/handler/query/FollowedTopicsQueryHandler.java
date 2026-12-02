package com.joutio.theme.application.handler.query;

import com.joutio.theme.application.service.FollowedTopicsService;
import com.joutio.theme.domain.model.FollowedTopicsResponse;
import com.joutio.theme.domain.query.TopicQuery;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

/** Les sujets suivis d'un joueur en ressource ; leurs entrées et sorties viennent de {@link FollowedTopicsService}. */
@Component
public class FollowedTopicsQueryHandler {

    private final FollowedTopicsService followedTopics;

    public FollowedTopicsQueryHandler(FollowedTopicsService followedTopics) {
        this.followedTopics = followedTopics;
    }

    @QueryHandler
    public FollowedTopicsResponse handle(TopicQuery.GetFollowedTopicsQuery query) {
        return followedTopics.read(query.userId());
    }
}
