package com.joutio.theme.application.handler.query;

import com.joutio.theme.domain.exception.QuestionReportProblems;
import com.joutio.theme.domain.model.QuestionReport;
import com.joutio.theme.domain.port.out.QuestionReportRepositoryPort;
import com.joutio.theme.domain.query.QuestionReportQuery;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class QuestionReportQueryHandler {

    private final QuestionReportRepositoryPort reportRepository;

    public QuestionReportQueryHandler(QuestionReportRepositoryPort reportRepository) {
        this.reportRepository = reportRepository;
    }

    @QueryHandler
    public QuestionReport handle(QuestionReportQuery.GetQuestionReportByIdQuery query) {
        return reportRepository.findById(query.reportId())
                .orElseThrow(() -> new QuestionReportProblems.QuestionReportNotFoundProblem(query.reportId()));
    }

    @QueryHandler
    public List<QuestionReport> handle(QuestionReportQuery.GetQuestionReportsByQuestionQuery query) {
        return reportRepository.findByQuestionId(query.questionId());
    }
}
