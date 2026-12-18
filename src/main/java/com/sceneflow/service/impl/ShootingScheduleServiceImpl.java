package com.sceneflow.service.impl;

import com.sceneflow.dto.ShootingScheduleRequest;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.entity.Scene;
import com.sceneflow.entity.ShootingSchedule;
import com.sceneflow.enums.ShootingStatus;
import com.sceneflow.repository.ShootingScheduleRepository;
import com.sceneflow.service.FilmProjectService;
import com.sceneflow.service.SceneService;
import com.sceneflow.service.ShootingScheduleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ShootingScheduleServiceImpl
        implements ShootingScheduleService {

    private final ShootingScheduleRepository scheduleRepository;
    private final FilmProjectService filmProjectService;
    private final SceneService sceneService;

    @Override
    @Transactional
    public ShootingSchedule createSchedule(
            Long projectId,
            ShootingScheduleRequest request,
            String email) {

        FilmProject project =
                filmProjectService.getProjectById(projectId, email);

        validateSchedule(project, request, null);

        Scene scene = sceneService.getSceneById(
                projectId, request.getSceneId(), email);

        ShootingSchedule schedule = ShootingSchedule.builder()
                .scene(scene)
                .startAt(request.getStartAt())
                .endAt(request.getEndAt())
                .status(request.getStatus())
                .notes(request.getNotes())
                .build();

        return scheduleRepository.save(schedule);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ShootingSchedule> getSchedules(
            Long projectId,
            String email) {

        filmProjectService.getProjectById(projectId, email);

        return scheduleRepository
                .findByScene_FilmProject_IdOrderByStartAtAsc(projectId);
    }

    @Override
    @Transactional(readOnly = true)
    public ShootingSchedule getScheduleById(
            Long projectId,
            Long scheduleId,
            String email) {

        filmProjectService.getProjectById(projectId, email);

        return scheduleRepository
                .findByIdAndScene_FilmProject_Id(scheduleId, projectId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Çekim planı bulunamadı."));
    }

    @Override
    @Transactional
    public ShootingSchedule updateSchedule(
            Long projectId,
            Long scheduleId,
            ShootingScheduleRequest request,
            String email) {

        ShootingSchedule schedule =
                getScheduleById(projectId, scheduleId, email);

        FilmProject project =
                filmProjectService.getProjectById(projectId, email);

        validateSchedule(project, request, scheduleId);

        Scene scene = sceneService.getSceneById(
                projectId, request.getSceneId(), email);

        schedule.setScene(scene);
        schedule.setStartAt(request.getStartAt());
        schedule.setEndAt(request.getEndAt());
        schedule.setStatus(request.getStatus());
        schedule.setNotes(request.getNotes());

        return scheduleRepository.save(schedule);
    }

    @Override
    @Transactional
    public void deleteSchedule(
            Long projectId,
            Long scheduleId,
            String email) {

        ShootingSchedule schedule =
                getScheduleById(projectId, scheduleId, email);

        scheduleRepository.delete(schedule);
    }

    private void validateSchedule(
            FilmProject project,
            ShootingScheduleRequest request,
            Long scheduleId) {

        if (request.getSceneId() == null) {
            throw new IllegalArgumentException(
                    "Sahne seçilmelidir.");
        }

        if (request.getStartAt() == null
                || request.getEndAt() == null) {

            throw new IllegalArgumentException(
                    "Başlangıç ve bitiş zamanı zorunludur.");
        }

        if (!request.getEndAt().isAfter(request.getStartAt())) {
            throw new IllegalArgumentException(
                    "Bitiş zamanı başlangıç zamanından sonra olmalıdır.");
        }

        if (request.getStartAt().toLocalDate()
                .isBefore(project.getStartDate())
                || request.getEndAt().toLocalDate()
                .isAfter(project.getEndDate())) {

            throw new IllegalArgumentException(
                    "Çekim tarihleri proje tarihleri arasında olmalıdır.");
        }

        if (request.getStatus() == null) {
            throw new IllegalArgumentException(
                    "Çekim durumu seçilmelidir.");
        }

        if (request.getNotes() != null
                && request.getNotes().length() > 2000) {

            throw new IllegalArgumentException(
                    "Notlar en fazla 2000 karakter olabilir.");
        }

        if (request.getStatus() != ShootingStatus.CANCELLED
                && request.getStatus() != ShootingStatus.POSTPONED) {

            long overlappingCount =
                    scheduleRepository.countOverlappingSchedules(
                            project.getId(),
                            request.getStartAt(),
                            request.getEndAt(),
                            List.of(
                                    ShootingStatus.CANCELLED,
                                    ShootingStatus.POSTPONED
                            ),
                            scheduleId
                    );

            if (overlappingCount > 0) {
                throw new IllegalArgumentException(
                        "Belirtilen zaman aralığında başka bir çekim bulunmaktadır.");
            }
        }
    }
}