package com.sceneflow.service.impl;

import com.sceneflow.dto.SceneRequest;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.entity.Scene;
import com.sceneflow.repository.SceneRepository;
import com.sceneflow.service.FilmProjectService;
import com.sceneflow.service.SceneService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SceneServiceImpl implements SceneService {

    private final SceneRepository sceneRepository;
    private final FilmProjectService filmProjectService;

    @Override
    @Transactional
    public Scene createScene(Long projectId,
                             SceneRequest request,
                             String email) {

        FilmProject project =
                filmProjectService.getProjectById(projectId, email);

        validateScene(request);

        if (sceneRepository.existsByFilmProjectIdAndSceneNumber(
                projectId, request.getSceneNumber())) {

            throw new IllegalArgumentException(
                    "Bu sahne numarası zaten kullanılmaktadır.");
        }

        Scene scene = Scene.builder()
                .filmProject(project)
                .sceneNumber(request.getSceneNumber())
                .title(request.getTitle().trim())
                .description(request.getDescription().trim())
                .location(request.getLocation().trim())
                .timeOfDay(request.getTimeOfDay())
                .sceneType(request.getSceneType())
                .estimatedDuration(request.getEstimatedDuration())
                .status(request.getStatus())
                .build();

        return sceneRepository.save(scene);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Scene> getScenes(Long projectId,
                                 String email) {

        filmProjectService.getProjectById(projectId, email);

        return sceneRepository
                .findByFilmProjectIdOrderBySceneNumberAsc(projectId);
    }

    @Override
    @Transactional(readOnly = true)
    public Scene getSceneById(Long projectId,
                              Long sceneId,
                              String email) {

        filmProjectService.getProjectById(projectId, email);

        return sceneRepository
                .findByIdAndFilmProjectId(sceneId, projectId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Sahne bulunamadı."));
    }

    @Override
    @Transactional
    public Scene updateScene(Long projectId,
                             Long sceneId,
                             SceneRequest request,
                             String email) {

        Scene scene = getSceneById(projectId, sceneId, email);

        validateScene(request);

        if (sceneRepository
                .existsByFilmProjectIdAndSceneNumberAndIdNot(
                        projectId,
                        request.getSceneNumber(),
                        sceneId)) {

            throw new IllegalArgumentException(
                    "Bu sahne numarası zaten kullanılmaktadır.");
        }

        scene.setSceneNumber(request.getSceneNumber());
        scene.setTitle(request.getTitle().trim());
        scene.setDescription(request.getDescription().trim());
        scene.setLocation(request.getLocation().trim());
        scene.setTimeOfDay(request.getTimeOfDay());
        scene.setSceneType(request.getSceneType());
        scene.setEstimatedDuration(request.getEstimatedDuration());
        scene.setStatus(request.getStatus());

        return sceneRepository.save(scene);
    }

    @Override
    @Transactional
    public void deleteScene(Long projectId,
                            Long sceneId,
                            String email) {

        Scene scene = getSceneById(projectId, sceneId, email);

        sceneRepository.delete(scene);
    }

    private void validateScene(SceneRequest request) {

        if (request.getSceneNumber() == null
                || request.getSceneNumber() < 1) {

            throw new IllegalArgumentException(
                    "Sahne numarası en az 1 olmalıdır.");
        }

        if (request.getTitle() == null
                || request.getTitle().trim().length() < 2
                || request.getTitle().trim().length() > 150) {

            throw new IllegalArgumentException(
                    "Sahne adı 2-150 karakter arasında olmalıdır.");
        }

        if (request.getDescription() == null
                || request.getDescription().isBlank()
                || request.getDescription().length() > 2000) {

            throw new IllegalArgumentException(
                    "Geçerli bir sahne açıklaması giriniz.");
        }

        if (request.getLocation() == null
                || request.getLocation().isBlank()
                || request.getLocation().length() > 200) {

            throw new IllegalArgumentException(
                    "Geçerli bir çekim mekânı giriniz.");
        }

        if (request.getEstimatedDuration() == null
                || request.getEstimatedDuration() < 1) {

            throw new IllegalArgumentException(
                    "Çekim süresi en az 1 dakika olmalıdır.");
        }

        if (request.getTimeOfDay() == null
                || request.getSceneType() == null
                || request.getStatus() == null) {

            throw new IllegalArgumentException(
                    "Sahne türü, zaman dilimi ve durum seçilmelidir.");
        }
    }
}