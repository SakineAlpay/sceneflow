package com.sceneflow.ci;

import com.sceneflow.dto.TestReportSummary;
import com.sceneflow.dto.TestReportSummary.TestCaseResult;
import com.sceneflow.enums.AiTestModule;
import com.sceneflow.service.ai.TestReportService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CiAgentTest {
    @TempDir Path dir;

    @Test
    void failureAndErrorKeepOnlyProjectLocation() throws Exception {
        Files.writeString(dir.resolve("TEST-com.sceneflow.service.GeneratedServiceTest.xml"), """
            <testsuite>
              <testcase classname="GeneratedServiceTest" name="amount">
                <failure type="AssertionError">private-value
                    at org.junit.Assert.fail(Assert.java:12)
                    at com.sceneflow.service.GeneratedServiceTest.amount(GeneratedServiceTest.java:33)
                    at com.sceneflow.Other.test(Other.java:10)
                </failure>
              </testcase>
              <testcase classname="GeneratedServiceTest" name="price">
                <error type="IllegalArgumentException">private-value
                    at com.sceneflow.service.impl.ExpenseServiceImpl.price(ExpenseServiceImpl.java:47)
                </error>
              </testcase>
            </testsuite>
            """);
        var summary = new TestReportService(dir.toString()).readReports(AiTestModule.BUDGET);
        assertEquals(2, summary.totalTests());
        assertThrows(IllegalStateException.class, () -> CiAgent.run(summary, p -> fail(), dir));
        CiAgent.diagnose(summary, prompt -> {
            assertTrue(prompt.contains("GeneratedServiceTest.java:33"));
            assertTrue(prompt.contains("ExpenseServiceImpl.java:47"));
            assertFalse(prompt.contains("private-value"));
            assertFalse(prompt.contains("Other.java"));
            return "Birim fiyatı kontrol edin.";
        }, dir);
        assertTrue(Files.readString(dir.resolve("failure-analysis.txt")).contains("Birim fiyatı"));
        assertFalse(Files.exists(dir.resolve("selected.txt")));
    }

    private TestReportSummary passed() {
        return new TestReportSummary(3,3,0,0,0,3,0,List.of(
                new TestCaseResult("com.sceneflow.service.UserServiceTest","register","PASSED",""),
                new TestCaseResult("com.sceneflow.integration.UserIT","save","PASSED",""),
                new TestCaseResult("com.sceneflow.e2e.UserTest","login","PASSED","")));
    }

    @Test
    void selectsOnlyReportedServiceClass() throws Exception {
        CiAgent.run(passed(), p -> "1\nregister kontrolü", dir);
        assertEquals("com.sceneflow.service.UserServiceTest", Files.readString(dir.resolve("selected.txt")));
    }

    @Test
    void outOfRangeChoiceStopsAgent() {
        assertThrows(IllegalStateException.class, () -> CiAgent.run(passed(), p -> "2\nregister", dir));
        assertFalse(Files.exists(dir.resolve("selected.txt")));
    }

    @Test
    void noFailureDoesNotInventDiagnosis() throws Exception {
        CiAgent.diagnose(passed(), p -> fail(), dir);
        assertTrue(Files.readString(dir.resolve("failure-analysis.txt")).contains("Hatalı test kaydı yok"));
    }
}
