package com.sceneflow.repository;

import com.sceneflow.entity.ShootingSchedule;
import com.sceneflow.enums.ShootingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ShootingScheduleRepository
        extends JpaRepository<ShootingSchedule, Long> {

    List<ShootingSchedule>
    findByScene_FilmProject_IdOrderByStartAtAsc(Long projectId);

    Optional<ShootingSchedule>
    findByIdAndScene_FilmProject_Id(Long id, Long projectId);

    @Query("""
            SELECT COUNT(s)
            FROM ShootingSchedule s
            WHERE s.scene.filmProject.id = :projectId
            AND s.startAt < :endAt
            AND s.endAt > :startAt
            AND s.status NOT IN :excludedStatuses
            AND (:scheduleId IS NULL OR s.id <> :scheduleId)
            """)
    long countOverlappingSchedules(
            @Param("projectId") Long projectId,
            @Param("startAt") LocalDateTime startAt,
            @Param("endAt") LocalDateTime endAt,
            @Param("excludedStatuses") List<ShootingStatus> excludedStatuses,
            @Param("scheduleId") Long scheduleId
    );

    long countByScene_FilmProject_Id(Long projectId);

    long countByScene_FilmProject_IdAndStatus(
            Long projectId, ShootingStatus status);
}