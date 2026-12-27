package com.sceneflow.controller;

import com.sceneflow.dto.BudgetSummary;
import com.sceneflow.entity.*;
import com.sceneflow.enums.SceneStatus;
import com.sceneflow.enums.ShootingStatus;
import com.sceneflow.service.*;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final com.sceneflow.service.impl.CrewAccessService access;
    private final UserService userService;
    private final FilmProjectService filmProjectService;
    private final SceneService sceneService;
    private final ShootingScheduleService shootingScheduleService;
    private final CrewMemberService crewMemberService;
    private final ExpenseService expenseService;

    @GetMapping("/director/dashboard")
    @Transactional(readOnly = true)
    public String directorDashboard(
            Model model,
            Principal principal) {

        String email = principal.getName();

        User user = userService.findByEmail(email);

        model.addAttribute("fullName", user.getFullName());

        List<FilmProject> projects =
                filmProjectService.getProjects(email);

        FilmProject featuredProject = projects.isEmpty()
                ? null
                : projects.get(0);

        long totalScenes = 0;
        long completedScenes = 0;
        long plannedShoots = 0;
        long crewCount = 0;

        int progress = 0;

        BigDecimal budgetUsage = BigDecimal.ZERO;

        List<UpcomingShoot> upcomingShoots = List.of();

        if (featuredProject != null) {

            Long projectId = featuredProject.getId();

            List<Scene> scenes =
                    sceneService.getScenes(projectId, email);

            totalScenes = scenes.stream()
                    .filter(scene ->
                            scene.getStatus() != SceneStatus.CANCELLED)
                    .count();

            completedScenes = scenes.stream()
                    .filter(scene ->
                            scene.getStatus() == SceneStatus.COMPLETED)
                    .count();

            if (totalScenes > 0) {
                progress = (int) Math.round(
                        completedScenes * 100.0 / totalScenes
                );
            }

            List<ShootingSchedule> schedules =
                    shootingScheduleService.getSchedules(
                            projectId, email);

            plannedShoots = schedules.stream()
                    .filter(schedule ->
                            schedule.getStatus() == ShootingStatus.PLANNED)
                    .count();

            upcomingShoots = schedules.stream()
                    .filter(schedule ->
                            schedule.getStatus() == ShootingStatus.PLANNED)
                    .filter(schedule ->
                            !schedule.getStartAt()
                                    .isBefore(LocalDateTime.now()))
                    .limit(5)
                    .map(schedule -> new UpcomingShoot(
                            schedule.getScene().getTitle(),
                            schedule.getScene().getLocation(),
                            schedule.getStartAt()
                    ))
                    .toList();

            crewCount = crewMemberService
                    .getCrewMembers(projectId, email)
                    .size();

            BudgetSummary summary =
                    expenseService.getBudgetSummary(
                            projectId, email);

            BigDecimal committedAmount =
                    summary.paidAmount().add(summary.pendingAmount());

            if (summary.totalBudget().signum() > 0) {

                budgetUsage = committedAmount
                        .multiply(BigDecimal.valueOf(100))
                        .divide(
                                summary.totalBudget(),
                                0,
                                RoundingMode.HALF_UP
                        );

            } else if (committedAmount.signum() > 0) {

                budgetUsage = BigDecimal.valueOf(100);
            }
        }

        model.addAttribute("featuredProject", featuredProject);
        model.addAttribute("totalScenes", totalScenes);
        model.addAttribute("completedScenes", completedScenes);
        model.addAttribute("plannedShoots", plannedShoots);
        model.addAttribute("crewCount", crewCount);
        model.addAttribute("progress", progress);
        model.addAttribute("budgetUsage", budgetUsage);
        model.addAttribute("upcomingShoots", upcomingShoots);

        return "director/dashboard";
    }

    @GetMapping("/crew/dashboard")
    public String crewDashboard(Model model, Principal principal) {
        return crewPage(model,principal,"dashboard","Ekip Merkezi");
    }

    @GetMapping("/crew/scenes")
    public String crewScenes(Model model, Principal principal) {
        return crewPage(model,principal,"scenes","Sahnelerim");
    }

    @GetMapping("/crew/schedule")
    public String crewSchedule(Model model, Principal principal) {
        return crewPage(model,principal,"schedule","Çekim takvimim");
    }

    @GetMapping("/crew/account")
    public String crewAccount(Model model, Principal principal) {
        return crewPage(model,principal,"account","Hesabım");
    }

    private String crewPage(Model model, Principal principal, String page, String heading) {
        User user = userService.findByEmail(principal.getName());
        model.addAttribute("fullName",user.getFullName());
        model.addAttribute("page",page);
        model.addAttribute("heading",heading);
        if ("account".equals(page)) model.addAttribute("accountEmail",user.getEmail());
        model.addAttribute("tasks",access.tasks(user));
        return "dashboard".equals(page) ? "crew/dashboard" : "crew/workspace";
    }

    public record UpcomingShoot(
            String title,
            String location,
            LocalDateTime startAt
    ) {
    }
}