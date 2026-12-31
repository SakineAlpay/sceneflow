package com.sceneflow.dto;

import java.util.List;

public record TestReportSummary(

        int totalTests,
        int passedTests,
        int failedTests,
        int errorTests,
        int skippedTests,
        int reportCount,
        int unreadableReports,

        List<TestCaseResult> testCases

) {

    public record TestCaseResult(

            String className,
            String testName,
            String status,
            String failureType,
            String location
    ) {
        public TestCaseResult(String className, String testName, String status, String failureType) {
            this(className, testName, status, failureType, "");
        }
    }

    public double getSuccessRate() {

        int executedTests = totalTests - skippedTests;

        if (executedTests == 0) {
            return 0;
        }

        return passedTests * 100.0 / executedTests;
    }
}