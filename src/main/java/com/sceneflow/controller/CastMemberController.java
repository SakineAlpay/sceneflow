package com.sceneflow.controller;

import com.sceneflow.dto.CastMemberRequest;
import com.sceneflow.entity.CastMember;
import com.sceneflow.enums.CastStatus;
import com.sceneflow.service.CastMemberService;
import com.sceneflow.service.FilmProjectService;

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
@RequestMapping("/director/projects/{projectId}/cast")
public class CastMemberController {

    private final CastMemberService castMemberService;
    private final FilmProjectService filmProjectService;

    // Oyuncu listeleme
    @GetMapping
    public String listCastMembers(
            @PathVariable Long projectId,
            Principal principal,
            Model model) {

        addProject(model, projectId, principal.getName());

        model.addAttribute("castMembers",
                castMemberService.getCastMembers(
                        projectId, principal.getName()));

        return "director/cast/list";
    }

    // Oyuncu ekleme formu
    @GetMapping("/new")
    public String createCastMemberPage(
            @PathVariable Long projectId,
            Principal principal,
            Model model) {

        prepareForm(model, projectId, principal.getName());

        model.addAttribute("castMemberRequest",
                new CastMemberRequest());

        return "director/cast/create";
    }

    // Oyuncu ekleme
    @PostMapping("/new")
    public String createCastMember(
            @PathVariable Long projectId,
            @Valid @ModelAttribute("castMemberRequest")
            CastMemberRequest request,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        prepareForm(model, projectId, principal.getName());

        if (bindingResult.hasErrors()) {
            return "director/cast/create";
        }

        try {

            castMemberService.createCastMember(
                    projectId, request, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Oyuncu başarıyla eklendi.");

            return redirectToList(projectId);

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());

            return "director/cast/create";
        }
    }

    // Oyuncu detayları
    @GetMapping("/{castMemberId}")
    public String castMemberDetails(
            @PathVariable Long projectId,
            @PathVariable Long castMemberId,
            Principal principal,
            Model model) {

        addProject(model, projectId, principal.getName());

        model.addAttribute("castMember",
                findCastMember(projectId, castMemberId,
                        principal.getName()));

        return "director/cast/detail";
    }

    // Oyuncu düzenleme formu
    @GetMapping("/{castMemberId}/edit")
    public String editCastMemberPage(
            @PathVariable Long projectId,
            @PathVariable Long castMemberId,
            Principal principal,
            Model model) {

        prepareForm(model, projectId, principal.getName());

        CastMember castMember = findCastMember(
                projectId, castMemberId, principal.getName());

        CastMemberRequest request = new CastMemberRequest();

        request.setFullName(castMember.getFullName());
        request.setCharacterName(castMember.getCharacterName());
        request.setEmail(castMember.getEmail());
        request.setPhone(castMember.getPhone());
        request.setDailyRate(castMember.getDailyRate());
        request.setStatus(castMember.getStatus());
        request.setNotes(castMember.getNotes());

        model.addAttribute("castMemberRequest", request);
        model.addAttribute("castMemberId", castMemberId);

        return "director/cast/edit";
    }

    // Oyuncu güncelleme
    @PostMapping("/{castMemberId}/edit")
    public String updateCastMember(
            @PathVariable Long projectId,
            @PathVariable Long castMemberId,
            @Valid @ModelAttribute("castMemberRequest")
            CastMemberRequest request,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        prepareForm(model, projectId, principal.getName());

        findCastMember(projectId, castMemberId,
                principal.getName());

        model.addAttribute("castMemberId", castMemberId);

        if (bindingResult.hasErrors()) {
            return "director/cast/edit";
        }

        try {

            castMemberService.updateCastMember(
                    projectId, castMemberId,
                    request, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Oyuncu bilgileri güncellendi.");

            return redirectToList(projectId);

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());

            return "director/cast/edit";
        }
    }

    // Oyuncu silme
    @PostMapping("/{castMemberId}/delete")
    public String deleteCastMember(
            @PathVariable Long projectId,
            @PathVariable Long castMemberId,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {

            castMemberService.deleteCastMember(
                    projectId, castMemberId,
                    principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Oyuncu başarıyla silindi.");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());
        }

        return redirectToList(projectId);
    }

    // Film projesi bilgileri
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

    // Form seçenekleri
    private void prepareForm(
            Model model, Long projectId, String email) {

        addProject(model, projectId, email);

        model.addAttribute("castStatuses", CastStatus.values());
    }

    // Oyuncu bulma
    private CastMember findCastMember(
            Long projectId, Long castMemberId, String email) {

        try {

            return castMemberService.getCastMemberById(
                    projectId, castMemberId, email);

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Oyuncu bulunamadı.");
        }
    }

    // Listeye yönlendirme
    private String redirectToList(Long projectId) {

        return "redirect:/director/projects/"
                + projectId + "/cast";
    }
}