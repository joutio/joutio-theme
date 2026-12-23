package com.joutio.theme.domain.query;

import com.joutio.theme.domain.model.QuestionAction;
import com.joutio.theme.domain.model.QuestionActionRules;
import org.jmolecules.architecture.cqrs.QueryModel;

import java.util.Set;

/** Une question de l'atelier vue par un lecteur, avec ce qu'il peut en faire ({@link QuestionActionRules}). */
@QueryModel
public record WorkshopQuestion(EditorQuestion question, Set<QuestionAction> actions) {

    public WorkshopQuestion {
        actions = Set.copyOf(actions);
    }
}
