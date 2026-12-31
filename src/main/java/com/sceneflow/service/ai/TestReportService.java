package com.sceneflow.service.ai;

import com.sceneflow.dto.TestReportSummary;
import com.sceneflow.enums.AiTestModule;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

@Service
public class TestReportService {

    // Yalnızca uygulamaya ait ilk Java çerçevesini al. Ham log ve hata mesajı taşınmaz.
    private static final java.util.regex.Pattern FRAME = java.util.regex.Pattern.compile(
            "(?m)^[ \\t]*at (com[.]sceneflow[.][\\w.$]{1,240}[(][\\w$]+[.]java:[0-9]{1,8}[)])[ \\t]*$");

    private static String location(Element element) {
        var match = FRAME.matcher(element.getTextContent());
        return match.find() ? match.group(1) : "";
    }

    private final Path reportsDirectory;

    public TestReportService(
            @Value("${sceneflow.ai.report-directory:target/surefire-reports}")
            String reportDirectory) {

        this.reportsDirectory = Path.of(reportDirectory)
                .toAbsolutePath()
                .normalize();
    }

    public TestReportSummary readReports(AiTestModule module) {

        List<TestReportSummary.TestCaseResult> testCases =
                new ArrayList<>();

        int reportCount = 0;
        int unreadableReports = 0;

        if (Files.isDirectory(reportsDirectory)) {

            try (Stream<Path> files = Files.list(reportsDirectory)) {

                List<Path> reportFiles = files
                        .filter(path -> Files.isRegularFile(
                                path, LinkOption.NOFOLLOW_LINKS))
                        .filter(path -> path.getFileName()
                                .toString().startsWith("TEST-"))
                        .filter(path -> path.getFileName()
                                .toString().endsWith(".xml"))
                        .sorted()
                        .toList();

                for (Path file : reportFiles) {

                    String fileName = file.getFileName().toString();

                    String className = fileName.substring(
                            5, fileName.length() - 4);

                    if (!module.matchesTest(className)) {
                        continue;
                    }

                    try {

                        testCases.addAll(readReport(file));
                        reportCount++;

                    } catch (Exception e) {

                        unreadableReports++;
                    }
                }

            } catch (Exception e) {

                throw new IllegalStateException(
                        "Test raporu dizini okunamadı.");
            }
        }

        int passed = 0;
        int failed = 0;
        int errors = 0;
        int skipped = 0;

        for (TestReportSummary.TestCaseResult testCase : testCases) {

            switch (testCase.status()) {

                case "PASSED" -> passed++;
                case "FAILED" -> failed++;
                case "ERROR" -> errors++;
                case "SKIPPED" -> skipped++;
            }
        }

        return new TestReportSummary(

                testCases.size(),
                passed,
                failed,
                errors,
                skipped,
                reportCount,
                unreadableReports,
                List.copyOf(testCases)
        );
    }

    private List<TestReportSummary.TestCaseResult> readReport(
            Path file) throws Exception {

        List<TestReportSummary.TestCaseResult> results =
                new ArrayList<>();

        DocumentBuilderFactory factory =
                DocumentBuilderFactory.newInstance();

        factory.setFeature(
                "http://apache.org/xml/features/disallow-doctype-decl",
                true);

        factory.setAttribute(
                XMLConstants.ACCESS_EXTERNAL_DTD, "");

        factory.setAttribute(
                XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");

        factory.setExpandEntityReferences(false);
        factory.setXIncludeAware(false);

        Document document = factory.newDocumentBuilder()
                .parse(file.toFile());

        NodeList testNodes =
                document.getElementsByTagName("testcase");

        for (int i = 0; i < testNodes.getLength(); i++) {

            Element testCase = (Element) testNodes.item(i);

            String className = testCase.getAttribute("classname");
            String testName = testCase.getAttribute("name");

            String status = "PASSED";
            String failureType = "";
            String source = "";

            if (testCase.getElementsByTagName("failure")
                    .getLength() > 0) {

                status = "FAILED";

                Element failure = (Element) testCase
                        .getElementsByTagName("failure").item(0);

                failureType = failure.getAttribute("type");
                source = location(failure);

            } else if (testCase.getElementsByTagName("error")
                    .getLength() > 0) {

                status = "ERROR";

                Element error = (Element) testCase
                        .getElementsByTagName("error").item(0);

                failureType = error.getAttribute("type");
                source = location(error);

            } else if (testCase.getElementsByTagName("skipped")
                    .getLength() > 0) {

                status = "SKIPPED";
            }

            results.add(new TestReportSummary.TestCaseResult(
                    className,
                    testName,
                    status,
                    failureType, source
            ));
        }

        return results;
    }
}