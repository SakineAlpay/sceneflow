package com.sceneflow.repository;

import com.sceneflow.entity.Scene;
import com.sceneflow.enums.SceneStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SceneRepository extends JpaRepository<Scene, Long> {

    List<Scene> findByFilmProjectIdOrderBySceneNumberAsc(
            Long filmProjectId);

    Optional<Scene> findByIdAndFilmProjectId(
            Long id, Long filmProjectId);

    boolean existsByFilmProjectIdAndSceneNumber(
            Long filmProjectId, Integer sceneNumber);

    boolean existsByFilmProjectIdAndSceneNumberAndIdNot(
            Long filmProjectId, Integer sceneNumber, Long id);

    long countByFilmProjectId(Long filmProjectId);

    long countByFilmProjectIdAndStatus(
            Long filmProjectId, SceneStatus status);
}