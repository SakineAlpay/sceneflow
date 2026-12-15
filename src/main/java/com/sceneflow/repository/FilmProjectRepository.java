package com.sceneflow.repository;

import com.sceneflow.entity.FilmProject;
import com.sceneflow.enums.ProjectStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FilmProjectRepository
        extends JpaRepository<FilmProject, Long> {

    List<FilmProject> findByDirectorIdOrderByCreatedAtDesc(
            Long directorId);

    Optional<FilmProject> findByIdAndDirectorId(
            Long id, Long directorId);

    boolean existsByTitleIgnoreCaseAndDirectorId(
            String title, Long directorId);

    long countByDirectorId(Long directorId);

    long countByDirectorIdAndStatus(
            Long directorId, ProjectStatus status);
}