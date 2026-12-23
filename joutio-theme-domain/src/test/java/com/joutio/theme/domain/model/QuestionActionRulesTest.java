package com.joutio.theme.domain.model;

import com.joutio.theme.domain.identifier.PlayerIdentifier;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QuestionActionRulesTest {

    private static final PlayerIdentifier WRITER = new PlayerIdentifier("writer");
    private static final PlayerIdentifier OTHER = new PlayerIdentifier("other");
    private static final TopicPermissions WRITER_RIGHTS = TopicPermissions.forMember(TopicTeamRole.WRITER, PlayerPlan.FREE);
    private static final TopicPermissions MANAGER_RIGHTS =
            TopicPermissions.forMember(TopicTeamRole.CREATOR, PlayerPlan.FREE);

    @Test
    void aWriter_editsArchivesAndDeletesHisPendingQuestion() {
        assertEquals(EnumSet.of(QuestionAction.EDIT, QuestionAction.ARCHIVE, QuestionAction.DELETE),
                QuestionActionRules.allowed(WRITER_RIGHTS, WRITER, WRITER, QuestionStatus.PENDING, false));
    }

    @Test
    void aWriter_resubmitsHisRejectedQuestion() {
        assertEquals(EnumSet.of(QuestionAction.EDIT, QuestionAction.RESUBMIT, QuestionAction.ARCHIVE,
                        QuestionAction.DELETE),
                QuestionActionRules.allowed(WRITER_RIGHTS, WRITER, WRITER, QuestionStatus.REJECTED, false));
    }

    @Test
    void aWriter_cannotTouchAnApprovedQuestionNorSomeoneElses() {
        assertEquals(Set.of(), QuestionActionRules.allowed(WRITER_RIGHTS, WRITER, WRITER, QuestionStatus.APPROVED,
                false));
        assertEquals(Set.of(), QuestionActionRules.allowed(WRITER_RIGHTS, WRITER, OTHER, QuestionStatus.PENDING,
                false));
    }

    @Test
    void aManager_moderatesAPendingQuestion() {
        assertEquals(EnumSet.of(QuestionAction.EDIT, QuestionAction.APPROVE, QuestionAction.REJECT,
                        QuestionAction.ARCHIVE, QuestionAction.DELETE),
                QuestionActionRules.allowed(MANAGER_RIGHTS, WRITER, OTHER, QuestionStatus.PENDING, false));
    }

    @Test
    void aManager_reinstatesASuspendedQuestionAndRestoresAnArchivedOne() {
        assertEquals(true, QuestionActionRules.allowed(MANAGER_RIGHTS, WRITER, OTHER, QuestionStatus.SUSPENDED, false)
                .contains(QuestionAction.REINSTATE));
        Set<QuestionAction> archived =
                QuestionActionRules.allowed(MANAGER_RIGHTS, WRITER, OTHER, QuestionStatus.ARCHIVED, false);
        assertEquals(true, archived.contains(QuestionAction.RESTORE));
        assertEquals(false, archived.contains(QuestionAction.ARCHIVE));
        assertEquals(false, archived.contains(QuestionAction.APPROVE));
    }

    @Test
    void aFrozenTopic_forbidsEditingOnly() {
        Set<QuestionAction> actions =
                QuestionActionRules.allowed(MANAGER_RIGHTS, WRITER, OTHER, QuestionStatus.APPROVED, true);
        assertEquals(EnumSet.of(QuestionAction.REJECT, QuestionAction.ARCHIVE, QuestionAction.DELETE), actions);
    }
}
