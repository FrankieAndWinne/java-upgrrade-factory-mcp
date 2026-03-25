package com.company.upgradefactory.app.service;

import com.company.upgradefactory.ai.service.AssessmentNarrativeService;
import com.company.upgradefactory.app.dto.AssessmentRequest;
import com.company.upgradefactory.app.dto.AssessmentResponse;
import com.company.upgradefactory.domain.enums.MigrationTier;
import com.company.upgradefactory.domain.model.AssessmentResult;
import com.company.upgradefactory.domain.model.RepoDescriptor;
import com.company.upgradefactory.domain.model.RuleMatch;
import com.company.upgradefactory.scanner.service.RepositoryScannerFacade;
import com.company.upgradefactory.scoring.service.ReadinessScoreCalculator;
import com.company.upgradefactory.scoring.service.RolloutStrategyAdvisor;
import com.company.upgradefactory.scoring.service.TierClassifier;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class AssessmentApplicationService {

    private final RepositoryScannerFacade repositoryScannerFacade = new RepositoryScannerFacade();
    private final ReadinessScoreCalculator readinessScoreCalculator = new ReadinessScoreCalculator();
    private final TierClassifier tierClassifier = new TierClassifier();
    private final RolloutStrategyAdvisor rolloutStrategyAdvisor = new RolloutStrategyAdvisor();
    private final AssessmentNarrativeService assessmentNarrativeService = new AssessmentNarrativeService();

    public AssessmentResponse assess(AssessmentRequest request) throws IOException {
        RepoDescriptor descriptor = new RepoDescriptor(
                request.repoName(),
                request.repoPath(),
                request.branch() == null ? "main" : request.branch(),
                request.targetJavaVersion() == null ? "21" : request.targetJavaVersion(),
                request.targetSpringBootVersion() == null ? "3.5.12" : request.targetSpringBootVersion()
        );

        var findings = repositoryScannerFacade.scan(descriptor);
        List<RuleMatch> blockers = new ArrayList<>();
        findings.forEach(finding -> blockers.add(new RuleMatch(
                finding.findingId(),
                true,
                switch (finding.category()) {
                    case JAKARTA -> 10;
                    case BUILD -> 5;
                    default -> 3;
                },
                finding.message(),
                finding.evidence()
        )));

        int readinessScore = readinessScoreCalculator.calculate(blockers);
        int automationSuitability = Math.max(100 - (blockers.size() * 8), 0);
        MigrationTier tier = tierClassifier.classify(readinessScore);
        AssessmentResult result = new AssessmentResult(
                descriptor,
                readinessScore,
                automationSuitability,
                tier,
                rolloutStrategyAdvisor.advise(tier, false),
                blockers,
                "Initial MVP assessment based on deterministic repository scanning."
        );

        return new AssessmentResponse(
                result.repoDescriptor().repoName(),
                result.readinessScore(),
                result.automationSuitability(),
                result.migrationTier().name(),
                result.rolloutStrategy().name(),
                result.blockers().stream().map(RuleMatch::recommendation).toList(),
                assessmentNarrativeService.summarize(result)
        );
    }
}
