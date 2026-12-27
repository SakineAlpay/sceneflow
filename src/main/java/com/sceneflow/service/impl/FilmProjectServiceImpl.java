package com.sceneflow.service.impl;

import com.sceneflow.dto.FilmProjectRequest;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.entity.User;
import com.sceneflow.enums.ProjectStatus;
import com.sceneflow.enums.Role;
import com.sceneflow.repository.FilmProjectRepository;
import com.sceneflow.service.FilmProjectService;
import com.sceneflow.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FilmProjectServiceImpl implements FilmProjectService {

    private final FilmProjectRepository filmProjectRepository;
    private final UserService userService;

    @Override
    @Transactional
    public FilmProject createProject(FilmProjectRequest request,
                                     String email) {

        User director = getDirector(email);

        validateProject(request);

        String title = request.getTitle().trim();

        if (filmProjectRepository
                .existsByTitleIgnoreCaseAndDirectorId(
                        title, director.getId())) {

            throw new IllegalArgumentException(
                    "Bu isimde bir film projeniz zaten mevcut.");
        }

        FilmProject project = FilmProject.builder()
                .title(title)
                .genre(request.getGenre().trim())
                .filmType(request.getFilmType().trim())
                .description(request.getDescription().trim())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .totalBudget(request.getTotalBudget())
                .status(ProjectStatus.PRE_PRODUCTION)
                .director(director)
                .build();

        if (request.getPoster() != null && !request.getPoster().isEmpty()) {
            project.setPosterData(PosterImage.read(request.getPoster()));
        }
        return filmProjectRepository.save(project);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FilmProject> getProjects(String email) {

        User director = getDirector(email);

        return filmProjectRepository
                .findByDirectorIdOrderByCreatedAtDesc(
                        director.getId());
    }

    @Override
    @Transactional(readOnly = true)
    public FilmProject getProjectById(Long projectId,
                                      String email) {

        User director = getDirector(email);

        return filmProjectRepository
                .findByIdAndDirectorId(projectId, director.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Film projesi bulunamadı."));
    }

    @Override
    @Transactional
    public FilmProject updateProject(Long projectId,
                                     FilmProjectRequest request,
                                     String email) {

        FilmProject project = getProjectById(projectId, email);

        validateProject(request);

        String newTitle = request.getTitle().trim();

        if (!project.getTitle().equalsIgnoreCase(newTitle)
                && filmProjectRepository
                .existsByTitleIgnoreCaseAndDirectorId(
                        newTitle, project.getDirector().getId())) {

            throw new IllegalArgumentException(
                    "Bu isimde bir film projeniz zaten mevcut.");
        }

        project.setTitle(newTitle);
        project.setGenre(request.getGenre().trim());
        project.setFilmType(request.getFilmType().trim());
        project.setDescription(request.getDescription().trim());
        project.setStartDate(request.getStartDate());
        project.setEndDate(request.getEndDate());
        project.setTotalBudget(request.getTotalBudget());

        if (request.getPoster() != null && !request.getPoster().isEmpty()) {
            project.setPosterData(PosterImage.read(request.getPoster()));
        }
        return filmProjectRepository.save(project);
    }

    @Override
    @Transactional
    public void deleteProject(Long projectId, String email) {

        FilmProject project = getProjectById(projectId, email);

        filmProjectRepository.delete(project);
    }

    private User getDirector(String email) {

        User user = userService.findByEmail(email);

        if (user.getRole() != Role.DIRECTOR || !user.isActive()) {
            throw new AccessDeniedException(
                    "Bu işlem için yetkiniz bulunmamaktadır.");
        }

        return user;
    }

    private void validateProject(FilmProjectRequest request) {

        if (request.getTitle() == null
                || request.getTitle().trim().length() < 2) {

            throw new IllegalArgumentException(
                    "Geçerli bir film adı giriniz.");
        }

        if (request.getStartDate() == null
                || request.getEndDate() == null) {

            throw new IllegalArgumentException(
                    "Başlangıç ve bitiş tarihleri zorunludur.");
        }

        if (request.getStartDate().isBefore(LocalDate.now())) {

            throw new IllegalArgumentException(
                    "Başlangıç tarihi geçmişte olamaz.");
        }

        if (request.getEndDate().isBefore(request.getStartDate())) {

            throw new IllegalArgumentException(
                    "Bitiş tarihi başlangıç tarihinden önce olamaz.");
        }

        if (request.getTotalBudget() == null
                || request.getTotalBudget()
                .compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Proje bütçesi negatif olamaz.");
        }
    }
}