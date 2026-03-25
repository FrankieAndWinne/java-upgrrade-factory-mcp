package com.company.upgradefactory.ai.service;

import com.company.upgradefactory.domain.model.AssessmentResult;

public class AssessmentNarrativeService {

    public String summarize(AssessmentResult result) {
        return "Repository %s is classified as %s with readiness score %d. Primary blockers count: %d."
                .formatted(
                        result.repoDescriptor().repoName(),
                        result.migrationTier(),
                        result.readinessScore(),
                        result.blockers().size());
    }
}
