package com.sceneflow.service.ai;

import com.sceneflow.dto.TestReportSummary;
import com.sceneflow.enums.AiTestModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TestReportServiceTest {

    @TempDir
    Path tempDir;

    private TestReportService testReportService;

    @BeforeEach
    void setUp() {
        testReportService =
                new TestReportService(tempDir.toString());
    }

    @Test
    void testDurumlariDogruHesaplanmali() throws IOException {

        raporOlustur("ExpenseServiceTest", """
                <testsuite>
                    <testcase classname="ExpenseServiceTest" name="test1"/>
                    <testcase classname="ExpenseServiceTest" name="test2">
                        <failure type="AssertionError"/>
                    </testcase>
                    <testcase classname="ExpenseServiceTest" name="test3">
                        <error type="IllegalStateException"/>
                    </testcase>
                    <testcase classname="ExpenseServiceTest" name="test4">
                        <skipped/>
                    </testcase>
                </testsuite>
                """);

        TestReportSummary summary =
                testReportService.readReports(AiTestModule.ALL);

        assertEquals(4, summary.totalTests());
        assertEquals(1, summary.passedTests());
        assertEquals(1, summary.failedTests());
        assertEquals(1, summary.errorTests());
        assertEquals(1, summary.skippedTests());
        assertEquals(1, summary.reportCount());

        assertEquals("FAILED",
                summary.testCases().get(1).status());

        assertEquals("AssertionError",
                summary.testCases().get(1).failureType());
    }

    @Test
    void birdenFazlaRaporBirlikteOkunmali() throws IOException {

        basariliRaporOlustur("ExpenseServiceTest");
        basariliRaporOlustur("SceneServiceTest");

        TestReportSummary summary =
                testReportService.readReports(AiTestModule.ALL);

        assertEquals(2, summary.totalTests());
        assertEquals(2, summary.passedTests());
        assertEquals(2, summary.reportCount());
    }

    @Test
    void raporlarModuleGoreFiltrelenmeli() throws IOException {

        basariliRaporOlustur("ExpenseServiceTest");
        basariliRaporOlustur("SceneServiceTest");

        TestReportSummary summary =
                testReportService.readReports(AiTestModule.BUDGET);

        assertEquals(1, summary.totalTests());

        assertEquals("ExpenseServiceTest",
                summary.testCases().get(0).className());
    }

    @Test
    void raporBulunmadigindaSonuclarSifirOlmali() {

        TestReportSummary summary =
                testReportService.readReports(AiTestModule.ALL);

        assertEquals(0, summary.totalTests());
        assertEquals(0, summary.reportCount());
        assertEquals(0.0, summary.getSuccessRate());
        assertTrue(summary.testCases().isEmpty());
    }

    @Test
    void bozukRaporDigerRaporlarinOkunmasiniEngellememeli()
            throws IOException {

        raporOlustur("ExpenseServiceTest", "<gecersiz>");
        basariliRaporOlustur("SceneServiceTest");

        TestReportSummary summary =
                testReportService.readReports(AiTestModule.ALL);

        assertEquals(1, summary.unreadableReports());
        assertEquals(1, summary.reportCount());
        assertEquals(1, summary.passedTests());
    }

    @Test
    void atlananTestlerBasariOraninaDahilEdilmemeli()
            throws IOException {

        raporOlustur("ExpenseServiceTest", """
                <testsuite>
                    <testcase classname="ExpenseServiceTest" name="test1"/>
                    <testcase classname="ExpenseServiceTest" name="test2">
                        <skipped/>
                    </testcase>
                </testsuite>
                """);

        TestReportSummary summary =
                testReportService.readReports(AiTestModule.ALL);

        assertEquals(100.0, summary.getSuccessRate());
    }

    @Test
    void doctypeIcerenXmlReddedilmeli() throws IOException {

        raporOlustur("ExpenseServiceTest", """
                <!DOCTYPE testsuite [
                    <!ENTITY deneme "ornek">
                ]>
                <testsuite>
                    <testcase classname="ExpenseServiceTest" name="&deneme;"/>
                </testsuite>
                """);

        TestReportSummary summary =
                testReportService.readReports(AiTestModule.ALL);

        assertEquals(1, summary.unreadableReports());
        assertEquals(0, summary.totalTests());
    }

    private void basariliRaporOlustur(String className)
            throws IOException {

        raporOlustur(className, """
                <testsuite>
                    <testcase classname="%s" name="basariliTest"/>
                </testsuite>
                """.formatted(className));
    }

    private void raporOlustur(String className, String xml)
            throws IOException {

        Files.writeString(
                tempDir.resolve("TEST-" + className + ".xml"),
                xml
        );
    }
}