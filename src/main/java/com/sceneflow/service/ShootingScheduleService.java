package com.sceneflow.service;

import com.sceneflow.dto.ShootingScheduleRequest;
import com.sceneflow.entity.ShootingSchedule;

import java.util.List;

public interface ShootingScheduleService {

    ShootingSchedule createSchedule(
            Long projectId,
            ShootingScheduleRequest request,
            String email);

    List<ShootingSchedule> getSchedules(
            Long projectId,
            String email);

    ShootingSchedule getScheduleById(
            Long projectId,
            Long scheduleId,
            String email);

    ShootingSchedule updateSchedule(
            Long projectId,
            Long scheduleId,
            ShootingScheduleRequest request,
            String email);

    void deleteSchedule(
            Long projectId,
            Long scheduleId,
            String email);
}