package com.sceneflow.service;

import com.sceneflow.dto.SceneRequest;
import com.sceneflow.entity.Scene;

import java.util.List;

public interface SceneService {

    Scene createScene(Long projectId,
                      SceneRequest request,
                      String email);

    List<Scene> getScenes(Long projectId,
                          String email);

    Scene getSceneById(Long projectId,
                       Long sceneId,
                       String email);

    Scene updateScene(Long projectId,
                      Long sceneId,
                      SceneRequest request,
                      String email);

    void deleteScene(Long projectId,
                     Long sceneId,
                     String email);
}