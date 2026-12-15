package com.sceneflow.service;

import com.sceneflow.dto.FilmProjectRequest;
import com.sceneflow.entity.FilmProject;

import java.util.List;

public interface FilmProjectService {

    FilmProject createProject(FilmProjectRequest request, String email);

    List<FilmProject> getProjects(String email);

    FilmProject getProjectById(Long projectId, String email);

    FilmProject updateProject(Long projectId,
                              FilmProjectRequest request,
                              String email);

    void deleteProject(Long projectId, String email);
}
