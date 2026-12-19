package com.sceneflow.controller;

import com.sceneflow.enums.AiAnalysisType;
import com.sceneflow.enums.AiTestModule;
import com.sceneflow.service.ai.GeminiService;
import com.sceneflow.service.ai.TestAgentService;
import com.sceneflow.service.ai.TestReportService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
@RequestMapping("/director/ai-tests")
public class AiTestController {

    private final GeminiService geminiService;
    private final TestAgentService testAgentService;
    private final TestReportService testReportService;

    @GetMapping
    public String testCenter(Model model) {

        prepareModel(
                model,
                AiTestModule.ALL,
                AiAnalysisType.REPORT);

        return "director/ai-tests/index";
    }

    @PostMapping("/analyze")
    public String analyze(
            @RequestParam AiTestModule module,
            @RequestParam AiAnalysisType analysisType,
            Model model) {

        prepareModel(model, module, analysisType);

        try {

            String result = testAgentService.analyze(
                    module, analysisType);

            model.addAttribute("analysisResult", result);

        } catch (IllegalArgumentException
                 | IllegalStateException e) {

            model.addAttribute("error", e.getMessage());
        }

        return "director/ai-tests/index";
    }

    private void prepareModel(
            Model model,
            AiTestModule module,
            AiAnalysisType analysisType) {

        model.addAttribute("summary",
                testReportService.readReports(AiTestModule.ALL));

        model.addAttribute("modules", AiTestModule.values());

        model.addAttribute("analysisTypes",
                AiAnalysisType.values());

        model.addAttribute("selectedModule", module);
        model.addAttribute("selectedAnalysisType", analysisType);

        model.addAttribute("aiConfigured",
                geminiService.isConfigured());

        model.addAttribute("aiModel",
                geminiService.getModel());
    }
}