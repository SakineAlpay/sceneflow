package com.sceneflow.controller;

import com.sceneflow.dto.SceneRequest;
import com.sceneflow.entity.Scene;
import com.sceneflow.enums.SceneStatus;
import com.sceneflow.enums.SceneType;
import com.sceneflow.enums.TimeOfDay;
import com.sceneflow.service.FilmProjectService;
import com.sceneflow.service.SceneService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
@RequestMapping("/director/projects/{projectId}/scenes")
public class SceneController {

    private final SceneService sceneService;
    private final FilmProjectService filmProjectService;

    // Sahne listeleme
    @GetMapping
    public String listScenes(
            @PathVariable Long projectId,
            Principal principal,
            Model model) {

        addProject(model, projectId, principal.getName());

        model.addAttribute("scenes",
                sceneService.getScenes(
                        projectId, principal.getName()));

        return "director/scenes/list";
    }

    // Sahne oluşturma formu
    @GetMapping("/new")
    public String createScenePage(
            @PathVariable Long projectId,
            Principal principal,
            Model model) {

        prepareForm(model, projectId, principal.getName());

        model.addAttribute("sceneRequest", new SceneRequest());

        return "director/scenes/create";
    }

    // Yeni sahne oluşturma
    @PostMapping("/new")
    public String createScene(
            @PathVariable Long projectId,
            @Valid @ModelAttribute("sceneRequest") SceneRequest request,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        prepareForm(model, projectId, principal.getName());

        if (bindingResult.hasErrors()) {
            return "director/scenes/create";
        }

        try {

            sceneService.createScene(
                    projectId, request, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Sahne başarıyla oluşturuldu.");

            return redirectToList(projectId);

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());

            return "director/scenes/create";
        }
    }

    // Sahne detayları
    @GetMapping("/{sceneId}")
    public String sceneDetails(
            @PathVariable Long projectId,
            @PathVariable Long sceneId,
            Principal principal,
            Model model) {

        addProject(model, projectId, principal.getName());

        model.addAttribute("scene",
                findScene(projectId, sceneId, principal.getName()));

        return "director/scenes/detail";
    }

    // Sahne düzenleme formu
    @GetMapping("/{sceneId}/edit")
    public String editScenePage(
            @PathVariable Long projectId,
            @PathVariable Long sceneId,
            Principal principal,
            Model model) {

        prepareForm(model, projectId, principal.getName());

        Scene scene = findScene(
                projectId, sceneId, principal.getName());

        SceneRequest request = new SceneRequest();

        request.setSceneNumber(scene.getSceneNumber());
        request.setTitle(scene.getTitle());
        request.setDescription(scene.getDescription());
        request.setLocation(scene.getLocation());
        request.setTimeOfDay(scene.getTimeOfDay());
        request.setSceneType(scene.getSceneType());
        request.setEstimatedDuration(scene.getEstimatedDuration());
        request.setStatus(scene.getStatus());

        model.addAttribute("sceneRequest", request);
        model.addAttribute("sceneId", sceneId);

        return "director/scenes/edit";
    }

    // Sahne güncelleme
    @PostMapping("/{sceneId}/edit")
    public String updateScene(
            @PathVariable Long projectId,
            @PathVariable Long sceneId,
            @Valid @ModelAttribute("sceneRequest") SceneRequest request,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        prepareForm(model, projectId, principal.getName());

        findScene(projectId, sceneId, principal.getName());

        model.addAttribute("sceneId", sceneId);

        if (bindingResult.hasErrors()) {
            return "director/scenes/edit";
        }

        try {

            sceneService.updateScene(
                    projectId, sceneId, request,
                    principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Sahne başarıyla güncellendi.");

            return redirectToList(projectId);

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());

            return "director/scenes/edit";
        }
    }

    // Sahne silme
    @PostMapping("/{sceneId}/delete")
    public String deleteScene(
            @PathVariable Long projectId,
            @PathVariable Long sceneId,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {

            sceneService.deleteScene(
                    projectId, sceneId, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Sahne başarıyla silindi.");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());
        }

        return redirectToList(projectId);
    }

    // Film projesi bilgilerini ekleme
    private void addProject(
            Model model, Long projectId, String email) {

        try {

            model.addAttribute("project",
                    filmProjectService.getProjectById(
                            projectId, email));

            model.addAttribute("projectId", projectId);

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Film projesi bulunamadı.");
        }
    }

    // Form seçeneklerini hazırlama
    private void prepareForm(
            Model model, Long projectId, String email) {

        addProject(model, projectId, email);

        model.addAttribute("sceneStatuses", SceneStatus.values());
        model.addAttribute("sceneTypes", SceneType.values());
        model.addAttribute("timeOfDays", TimeOfDay.values());
    }

    // Sahne bulma
    private Scene findScene(
            Long projectId, Long sceneId, String email) {

        try {

            return sceneService.getSceneById(
                    projectId, sceneId, email);

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Sahne bulunamadı.");
        }
    }

    // Sahne listesine yönlendirme
    private String redirectToList(Long projectId) {

        return "redirect:/director/projects/"
                + projectId + "/scenes";
    }
}