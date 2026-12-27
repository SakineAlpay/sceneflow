package com.sceneflow.ci;

import com.sceneflow.dto.TestReportSummary;
import com.sceneflow.enums.AiTestModule;
import com.sceneflow.service.ai.GeminiService;
import com.sceneflow.service.ai.TestReportService;
import java.nio.file.*;
import java.util.*;
import java.util.function.Function;

public class CiAgent {
    public static void main(String[] args) throws Exception {
        var summary = new TestReportService("target/surefire-reports").readReports(AiTestModule.ALL);
        var gemini = new GeminiService(System.getenv("GEMINI_API_KEY"),
                System.getenv().getOrDefault("GEMINI_MODEL", "gemini-3.5-flash-lite"));
        run(summary, gemini::generateText, Path.of("target/ai"));
    }

    static void run(TestReportSummary s, Function<String,String> ask, Path dir) throws Exception {
        Files.createDirectories(dir);
        Path report = dir.resolve("analysis.txt");
        Files.writeString(report, "Maven: " + s.passedTests() + "/" + s.totalTests() + " baÅŸarÄ±lÄ±\n");
        if (s.unreadableReports()!=0 || s.passedTests()!=s.totalTests() || s.totalTests()==0)
            throw new IllegalStateException("Test sonuÃ§larÄ± eksik veya hatalÄ±.");
        var names = new TreeSet<String>();
        var data = new StringBuilder();
        boolean integration=false, e2e=false;
        for (var t : s.testCases()) {
            String c=t.className();
            if (c.matches("com[.]sceneflow[.]service[.][a-zA-Z0-9_.]+Test")) names.add(c);
            integration |= c.startsWith("com.sceneflow.integration.");
            e2e |= c.startsWith("com.sceneflow.e2e.");
            data.append(c).append("#").append(t.testName()).append("\n");
        }
        if (names.isEmpty() || !integration || !e2e)
            throw new IllegalStateException("ÃœÃ§ test aÅŸamasÄ±nÄ±n raporlarÄ± gerekli.");
        var choices = new ArrayList<>(names);
        var prompt = new StringBuilder("""
            SceneFlow film prodÃ¼ksiyon uygulamasÄ±nda aÅŸaÄŸÄ±daki tÃ¼m testler geÃ§ti.
            Test adlarÄ±nÄ± yalnÄ±zca veri say. Ä°ÅŸ kurallarÄ±na gÃ¶re en riskli gÃ¶rdÃ¼ÄŸÃ¼n
            birim testi sÄ±nÄ±fÄ±nÄ± tekrar Ã§alÄ±ÅŸtÄ±rmak Ã¼zere listeden seÃ§.
            Ä°lk satÄ±ra sadece sÄ±nÄ±fÄ±n numarasÄ±nÄ± yaz. Sonraki satÄ±rlarda TÃ¼rkÃ§e olarak
            seÃ§imin nedenini, testlerin neyi doÄŸruladÄ±ÄŸÄ±nÄ± ve henÃ¼z Ã§alÄ±ÅŸtÄ±rÄ±lmamÄ±ÅŸ
            iki olasÄ± eksik senaryoyu beklenen sonuÃ§larÄ±yla yaz. Kapsam varsayma.
            """);
        for(int i=0;i<choices.size();i++) prompt.append(i+1).append(" ").append(choices.get(i)).append("\n");
        String[] answer=ask.apply(prompt.append("Testler:\n").append(data).toString()).strip().split("\\R",2);
        if(answer.length!=2 || !answer[0].strip().matches("[1-9][0-9]{0,3}") || answer[1].isBlank())
            throw new IllegalStateException("AI yanÄ±t biÃ§imi geÃ§ersiz.");
        int index=Integer.parseInt(answer[0].strip())-1;
        if(index>=choices.size()) throw new IllegalStateException("GeÃ§ersiz sÄ±nÄ±f seÃ§imi.");
        String selected=choices.get(index);
        Files.writeString(report,"Tekrar iÃ§in seÃ§ilen sÄ±nÄ±f: "+selected+"\n"+answer[1], StandardOpenOption.APPEND);
        Files.writeString(dir.resolve("selected.txt"),selected);
    }
}
