package com.sceneflow.controller;

import com.sceneflow.dto.FilmProjectRequest;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.service.FilmProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
@RequestMapping("/director/projects")
public class FilmProjectController {

    private final FilmProjectService filmProjectService;

    // Projeleri listeleme
    @GetMapping
    public String listProjects(Model model, Principal principal) {

        model.addAttribute("projects",
                filmProjectService.getProjects(principal.getName()));

        return "director/projects/list";
    }

    // Yeni proje formunu açma
    @GetMapping("/new")
    public String createProjectPage(Model model) {

        model.addAttribute("projectRequest", new FilmProjectRequest());

        return "director/projects/create";
    }

    // Yeni proje oluşturma
    @PostMapping("/new")
    public String createProject(
            @Valid @ModelAttribute("projectRequest")
            FilmProjectRequest request,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            return "director/projects/create";
        }

        try {

            filmProjectService.createProject(
                    request, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Film projesi başarıyla oluşturuldu.");

            return "redirect:/director/projects";

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());

            return "director/projects/create";
        }
    }

    // Proje detaylarını görüntüleme
    @GetMapping("/{id}")
    public String projectDetails(
            @PathVariable Long id,
            Principal principal,
            Model model) {

        try {

            model.addAttribute("project",
                    filmProjectService.getProjectById(
                            id, principal.getName()));

            return "director/projects/detail";

        } catch (IllegalArgumentException e) {

            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND,
                    "Film projesi bulunamadı.");
        }
    }

    // Proje düzenleme formunu açma
    @GetMapping("/{id}/edit")
    public String editProjectPage(
            @PathVariable Long id,
            Principal principal,
            Model model) {

        FilmProject project;

        try {

            project = filmProjectService.getProjectById(
                    id, principal.getName());

        } catch (IllegalArgumentException e) {

            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.NOT_FOUND,
                    "Film projesi bulunamadı.");
        }

        FilmProjectRequest request = new FilmProjectRequest();

        request.setTitle(project.getTitle());
        request.setGenre(project.getGenre());
        request.setFilmType(project.getFilmType());
        request.setDescription(project.getDescription());
        request.setStartDate(project.getStartDate());
        request.setEndDate(project.getEndDate());
        request.setTotalBudget(project.getTotalBudget());

        model.addAttribute("projectRequest", request);
        model.addAttribute("projectId", id);

        return "director/projects/edit";
    }

    // Projeyi güncelleme
    @PostMapping("/{id}/edit")
    public String updateProject(
            @PathVariable Long id,
            @Valid @ModelAttribute("projectRequest")
            FilmProjectRequest request,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        model.addAttribute("projectId", id);

        if (bindingResult.hasErrors()) {
            return "director/projects/edit";
        }

        try {

            filmProjectService.updateProject(
                    id, request, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Film projesi başarıyla güncellendi.");

            return "redirect:/director/projects/" + id;

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());

            return "director/projects/edit";
        }
    }

    // Projeyi silme
    @PostMapping("/{id}/delete")
    public String deleteProject(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {

            filmProjectService.deleteProject(
                    id, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Film projesi başarıyla silindi.");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());
        }

        return "redirect:/director/projects";
    }
}