package com.joutio.theme.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.Setter;

/** Un membre de l'équipe d'un sujet, créateur compris ({@code topic_member}). */
@Getter
@Setter
@Embeddable
public class TopicMemberJpaEmbeddable {

    @Column(name = "member_id", nullable = false)
    private String memberId;

    @Column(name = "role", nullable = false, length = 16)
    private String role;
}
