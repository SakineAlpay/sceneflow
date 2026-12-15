package com.sceneflow.controller;

import com.sceneflow.dto.CrewMemberRequest;
import com.sceneflow.entity.CrewMember;
import com.sceneflow.enums.CrewDepartment;
import com.sceneflow.enums.CrewStatus;
import com.sceneflow.service.CrewMemberService;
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
@RequestMapping("/director/projects/{projectId}/crew")
public class CrewMemberController {

    private final CrewMemberService crewMemberService;
    private final FilmProjectService filmProjectService;

    // Ekip üyelerini listeleme
    @GetMapping
    public String listCrewMembers(
            @PathVariable Long projectId,
            Principal principal,
            Model model) {

        addProject(model, projectId, principal.getName());

        model.addAttribute("crewMembers",
                crewMemberService.getCrewMembers(
                        projectId, principal.getName()));

        return "director/crew/list";
    }

    // Ekip üyesi ekleme formu
    @GetMapping("/new")
    public String createCrewMemberPage(
            @PathVariable Long projectId,
            Principal principal,
            Model model) {

        prepareForm(model, projectId, principal.getName());

        model.addAttribute("crewMemberRequest",
                new CrewMemberRequest());

        return "director/crew/create";
    }

    // Ekip üyesi ekleme
    @PostMapping("/new")
    public String createCrewMember(
            @PathVariable Long projectId,
            @Valid @ModelAttribute("crewMemberRequest")
            CrewMemberRequest request,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        prepareForm(model, projectId, principal.getName());

        if (bindingResult.hasErrors()) {
            return "director/crew/create";
        }

        try {

            crewMemberService.createCrewMember(
                    projectId, request, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Ekip üyesi başarıyla eklendi.");

            return redirectToList(projectId);

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());

            return "director/crew/create";
        }
    }

    // Ekip üyesi detayları
    @GetMapping("/{crewMemberId}")
    public String crewMemberDetails(
            @PathVariable Long projectId,
            @PathVariable Long crewMemberId,
            Principal principal,
            Model model) {

        addProject(model, projectId, principal.getName());

        model.addAttribute("crewMember",
                findCrewMember(projectId, crewMemberId,
                        principal.getName()));

        return "director/crew/detail";
    }

    // Ekip üyesi düzenleme formu
    @GetMapping("/{crewMemberId}/edit")
    public String editCrewMemberPage(
            @PathVariable Long projectId,
            @PathVariable Long crewMemberId,
            Principal principal,
            Model model) {

        prepareForm(model, projectId, principal.getName());

        CrewMember crewMember = findCrewMember(
                projectId, crewMemberId, principal.getName());

        CrewMemberRequest request = new CrewMemberRequest();

        request.setFullName(crewMember.getFullName());
        request.setDepartment(crewMember.getDepartment());
        request.setPosition(crewMember.getPosition());
        request.setEmail(crewMember.getEmail());
        request.setPhone(crewMember.getPhone());
        request.setDailyRate(crewMember.getDailyRate());
        request.setStatus(crewMember.getStatus());
        request.setNotes(crewMember.getNotes());

        model.addAttribute("crewMemberRequest", request);
        model.addAttribute("crewMemberId", crewMemberId);

        return "director/crew/edit";
    }

    // Ekip üyesi güncelleme
    @PostMapping("/{crewMemberId}/edit")
    public String updateCrewMember(
            @PathVariable Long projectId,
            @PathVariable Long crewMemberId,
            @Valid @ModelAttribute("crewMemberRequest")
            CrewMemberRequest request,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        prepareForm(model, projectId, principal.getName());

        findCrewMember(projectId, crewMemberId,
                principal.getName());

        model.addAttribute("crewMemberId", crewMemberId);

        if (bindingResult.hasErrors()) {
            return "director/crew/edit";
        }

        try {

            crewMemberService.updateCrewMember(
                    projectId, crewMemberId,
                    request, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Ekip üyesinin bilgileri güncellendi.");

            return redirectToList(projectId);

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());

            return "director/crew/edit";
        }
    }

    // Ekip üyesi silme
    @PostMapping("/{crewMemberId}/delete")
    public String deleteCrewMember(
            @PathVariable Long projectId,
            @PathVariable Long crewMemberId,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {

            crewMemberService.deleteCrewMember(
                    projectId, crewMemberId,
                    principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Ekip üyesi başarıyla silindi.");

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

    // Form seçeneklerini hazırlama
    private void prepareForm(
            Model model, Long projectId, String email) {

        addProject(model, projectId, email);

        model.addAttribute("crewDepartments",
                CrewDepartment.values());

        model.addAttribute("crewStatuses",
                CrewStatus.values());
    }

    // Ekip üyesi bulma
    private CrewMember findCrewMember(
            Long projectId, Long crewMemberId, String email) {

        try {

            return crewMemberService.getCrewMemberById(
                    projectId, crewMemberId, email);

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Ekip üyesi bulunamadı.");
        }
    }

    // Listeye yönlendirme
    private String redirectToList(Long projectId) {

        return "redirect:/director/projects/"
                + projectId + "/crew";
    }
}