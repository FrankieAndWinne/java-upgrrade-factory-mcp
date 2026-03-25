package com.company.upgradefactory.scanner.service;

import com.company.upgradefactory.domain.enums.FindingCategory;
import com.company.upgradefactory.domain.enums.Severity;
import com.company.upgradefactory.domain.model.RepoDescriptor;
import com.company.upgradefactory.domain.model.ScanFinding;
import com.company.upgradefactory.scanner.maven.PomScanner;
import com.company.upgradefactory.scanner.source.JavaImportScanner;
import org.apache.maven.model.Model;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class RepositoryScannerFacade {

    private final PomScanner pomScanner = new PomScanner();
    private final JavaImportScanner javaImportScanner = new JavaImportScanner();

    public List<ScanFinding> scan(RepoDescriptor descriptor) throws IOException {
        List<ScanFinding> findings = new ArrayList<>();
        Path repoPath = Path.of(descriptor.repoPath());

        pomScanner.scan(repoPath.resolve("pom.xml")).ifPresent(model -> addPomFindings(findings, model));

        List<String> javaxImports = javaImportScanner.findImports(repoPath.resolve("src/main/java"), "javax.");
        if (!javaxImports.isEmpty()) {
            findings.add(new ScanFinding(
                    "FIND-JAKARTA-001",
                    FindingCategory.JAKARTA,
                    Severity.HIGH,
                    "javax imports detected",
                    javaxImports,
                    List.of(repoPath.resolve("src/main/java").toString()),
                    Map.of("count", javaxImports.size())
            ));
        }
        return findings;
    }

    private void addPomFindings(List<ScanFinding> findings, Model model) {
        String javaVersion = model.getProperties().getProperty("java.version", "unknown");
        findings.add(new ScanFinding(
                "FIND-BUILD-001",
                FindingCategory.BUILD,
                Severity.MEDIUM,
                "Detected declared java.version=" + javaVersion,
                List.of(javaVersion),
                List.of("pom.xml"),
                Map.of("javaVersion", javaVersion)
        ));
    }
}
