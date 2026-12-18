package com.sceneflow.controller;

import com.sceneflow.dto.ShootingScheduleRequest;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.entity.ShootingSchedule;
import com.sceneflow.enums.ShootingStatus;
import com.sceneflow.service.FilmProjectService;
import com.sceneflow.service.SceneService;
import com.sceneflow.service.ShootingScheduleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Controller
@RequiredArgsConstructor
@RequestMapping("/director/projects/{projectId}/schedule")
public class ShootingScheduleController {

    private final ShootingScheduleService scheduleService;
    private final FilmProjectService filmProjectService;
    private final SceneService sceneService;

    @GetMapping
    public String listSchedules(
            @PathVariable Long projectId,
            @RequestParam(required = false) String month,
            Principal principal,
            Model model) {

        FilmProject project = addProject(
                model, projectId, principal.getName());

        List<ShootingSchedule> schedules =
                scheduleService.getSchedules(
                        projectId, principal.getName());

        YearMonth selectedMonth = YearMonth.from(project.getStartDate());

        if (month != null) {
            try {
                selectedMonth = YearMonth.parse(month);
            } catch (DateTimeParseException ignored) {
            }
        }

        LocalDate firstDay = selectedMonth.atDay(1)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        Map<LocalDate, List<ShootingSchedule>> calendarDays =
                new LinkedHashMap<>();

        for (int i = 0; i < 42; i++) {

            LocalDate day = firstDay.plusDays(i);

            List<ShootingSchedule> dailySchedules = schedules.stream()
                    .filter(schedule ->
                            schedule.getStartAt().isBefore(
                                    day.plusDays(1).atStartOfDay())
                                    && schedule.getEndAt().isAfter(
                                    day.atStartOfDay()))
                    .toList();

            calendarDays.put(day, dailySchedules);
        }

        model.addAttribute("schedules", schedules);
        model.addAttribute("calendarDays", calendarDays);
        model.addAttribute("selectedMonth", selectedMonth);
        model.addAttribute("previousMonth", selectedMonth.minusMonths(1));
        model.addAttribute("nextMonth", selectedMonth.plusMonths(1));

        model.addAttribute("monthTitle", selectedMonth.format(
                DateTimeFormatter.ofPattern(
                        "MMMM yyyy", Locale.forLanguageTag("tr-TR"))));

        model.addAttribute("today", LocalDate.now());

        model.addAttribute("plannedCount", schedules.stream()
                .filter(s -> s.getStatus() == ShootingStatus.PLANNED)
                .count());

        model.addAttribute("completedCount", schedules.stream()
                .filter(s -> s.getStatus() == ShootingStatus.COMPLETED)
                .count());

        return "director/schedule/list";
    }

    @GetMapping("/new")
    public String createSchedulePage(
            @PathVariable Long projectId,
            Principal principal,
            Model model) {

        prepareForm(model, projectId, principal.getName());

        model.addAttribute("scheduleRequest",
                new ShootingScheduleRequest());

        model.addAttribute("editing", false);

        return "director/schedule/form";
    }

    @PostMapping("/new")
    public String createSchedule(
            @PathVariable Long projectId,
            @Valid @ModelAttribute("scheduleRequest")
            ShootingScheduleRequest request,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        prepareForm(model, projectId, principal.getName());
        model.addAttribute("editing", false);

        if (bindingResult.hasErrors()) {
            return "director/schedule/form";
        }

        try {
            scheduleService.createSchedule(
                    projectId, request, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Çekim planı başarıyla oluşturuldu.");

            redirectAttributes.addAttribute(
                    "month", YearMonth.from(request.getStartAt()));

            return redirectToList(projectId);

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());
            return "director/schedule/form";
        }
    }

    @GetMapping("/{scheduleId}/edit")
    public String editSchedulePage(
            @PathVariable Long projectId,
            @PathVariable Long scheduleId,
            Principal principal,
            Model model) {

        prepareForm(model, projectId, principal.getName());

        ShootingSchedule schedule = scheduleService.getScheduleById(
                projectId, scheduleId, principal.getName());

        ShootingScheduleRequest request =
                new ShootingScheduleRequest();

        request.setSceneId(schedule.getScene().getId());
        request.setStartAt(schedule.getStartAt());
        request.setEndAt(schedule.getEndAt());
        request.setStatus(schedule.getStatus());
        request.setNotes(schedule.getNotes());

        model.addAttribute("scheduleRequest", request);
        model.addAttribute("scheduleId", scheduleId);
        model.addAttribute("editing", true);

        return "director/schedule/form";
    }

    @PostMapping("/{scheduleId}/edit")
    public String updateSchedule(
            @PathVariable Long projectId,
            @PathVariable Long scheduleId,
            @Valid @ModelAttribute("scheduleRequest")
            ShootingScheduleRequest request,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {

        prepareForm(model, projectId, principal.getName());

        model.addAttribute("scheduleId", scheduleId);
        model.addAttribute("editing", true);

        if (bindingResult.hasErrors()) {
            return "director/schedule/form";
        }

        try {
            scheduleService.updateSchedule(
                    projectId, scheduleId,
                    request, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Çekim planı başarıyla güncellendi.");

            redirectAttributes.addAttribute(
                    "month", YearMonth.from(request.getStartAt()));

            return redirectToList(projectId);

        } catch (IllegalArgumentException e) {

            model.addAttribute("error", e.getMessage());
            return "director/schedule/form";
        }
    }

    @PostMapping("/{scheduleId}/delete")
    public String deleteSchedule(
            @PathVariable Long projectId,
            @PathVariable Long scheduleId,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        try {
            scheduleService.deleteSchedule(
                    projectId, scheduleId, principal.getName());

            redirectAttributes.addFlashAttribute(
                    "success", "Çekim planı başarıyla silindi.");

        } catch (IllegalArgumentException e) {

            redirectAttributes.addFlashAttribute(
                    "error", e.getMessage());
        }

        return redirectToList(projectId);
    }

    private FilmProject addProject(
            Model model, Long projectId, String email) {

        FilmProject project =
                filmProjectService.getProjectById(projectId, email);

        model.addAttribute("project", project);
        model.addAttribute("projectId", projectId);

        model.addAttribute("statusLabels", Map.of(
                ShootingStatus.PLANNED, "Planlandı",
                ShootingStatus.IN_PROGRESS, "Devam Ediyor",
                ShootingStatus.COMPLETED, "Tamamlandı",
                ShootingStatus.POSTPONED, "Ertelendi",
                ShootingStatus.CANCELLED, "İptal Edildi"
        ));

        return project;
    }

    private void prepareForm(
            Model model, Long projectId, String email) {

        addProject(model, projectId, email);

        model.addAttribute("scenes",
                sceneService.getScenes(projectId, email));
    }

    private String redirectToList(Long projectId) {
        return "redirect:/director/projects/"
                + projectId + "/schedule";
    }
}