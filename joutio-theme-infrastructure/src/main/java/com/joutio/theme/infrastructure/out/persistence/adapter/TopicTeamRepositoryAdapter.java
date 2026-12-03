package com.joutio.theme.infrastructure.out.persistence.adapter;

import com.joutio.theme.domain.model.TopicTeamRole;
import com.joutio.theme.domain.port.out.TopicTeamRepositoryPort;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class TopicTeamRepositoryAdapter implements TopicTeamRepositoryPort {
    private final JdbcTemplate jdbc;

    public TopicTeamRepositoryAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Map<String, TopicTeamRole> members(String topicId) {
        Map<String, TopicTeamRole> result = new LinkedHashMap<>();
        jdbc.query(
                "SELECT creator_id FROM topic_entry WHERE topic_id = ?",
                rs -> {
                    result.put(rs.getString(1), TopicTeamRole.CREATOR);
                },
                topicId);
        jdbc.query(
                "SELECT user_id, role FROM topic_team_member WHERE topic_id = ? ORDER BY user_id",
                rs -> {
                    result.putIfAbsent(rs.getString(1), TopicTeamRole.valueOf(rs.getString(2)));
                },
                topicId);
        return result;
    }
}
