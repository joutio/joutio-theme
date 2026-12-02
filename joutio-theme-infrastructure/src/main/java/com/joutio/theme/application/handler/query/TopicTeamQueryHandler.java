package com.joutio.theme.application.handler.query;

import com.joutio.theme.application.service.TopicCountersService;
import com.joutio.theme.application.service.TopicTeamService;
import com.joutio.theme.domain.model.QuestionReportsResponse;
import com.joutio.theme.domain.model.TopicQueueResponse;
import com.joutio.theme.domain.model.TopicStatsResponse;
import com.joutio.theme.domain.model.TopicTeam;
import com.joutio.theme.domain.model.TopicTeamResponse;
import com.joutio.theme.domain.model.TopicsByMemberResponse;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;
import com.joutio.theme.domain.query.QuestionReportQuery;
import com.joutio.theme.domain.query.TopicQuery;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

/** Équipe, atelier et compteurs : l'équipe pour les commandes, et les ressources ({@link TopicTeamService}, {@link TopicCountersService}). */
@Component
public class TopicTeamQueryHandler {
    private final TopicTeamRepositoryPort teams;
    private final TopicTeamService teamResources;
    private final TopicCountersService queues;

    public TopicTeamQueryHandler(TopicTeamRepositoryPort teams, TopicTeamService teamResources,
                                 TopicCountersService queues) {
        this.teams = teams;
        this.teamResources = teamResources;
        this.queues = queues;
    }

    @QueryHandler
    public TopicTeam handle(TopicQuery.GetTopicMembersQuery query) {
        return new TopicTeam(teams.members(query.topicId()));
    }

    /** L'équipe en ressource, {@code null} sans sujet ; ses événements viennent de la projection. */
    @QueryHandler
    public TopicTeamResponse handle(TopicQuery.GetTopicTeamQuery query) {
        return teamResources.team(query.topicId());
    }

    @QueryHandler
    public TopicsByMemberResponse handle(TopicQuery.GetTopicsByMemberQuery query) {
        return teamResources.topicsByMember(query.userId());
    }

    /** Les compteurs du sujet, {@code null} sans sujet. */
    @QueryHandler
    public TopicStatsResponse handle(TopicQuery.GetTopicStatsQuery query) {
        return queues.stats(query.topicId());
    }

    @QueryHandler
    public TopicQueueResponse handle(TopicQuery.GetTopicQueueQuery query) {
        return queues.queue(query.topicId());
    }

    @QueryHandler
    public QuestionReportsResponse handle(QuestionReportQuery.GetQuestionReportsQuery query) {
        return queues.questionReports(query.viewerId(), query.topicId());
    }
}
