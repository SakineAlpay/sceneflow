package com.sceneflow.service;

import com.sceneflow.dto.SceneRequest;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.entity.Scene;
import com.sceneflow.enums.SceneStatus;
import com.sceneflow.enums.SceneType;
import com.sceneflow.enums.TimeOfDay;
import com.sceneflow.repository.SceneRepository;
import com.sceneflow.service.impl.SceneServiceImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SceneServiceTest {

    @Mock
    private SceneRepository sceneRepository;

    @Mock
    private FilmProjectService filmProjectService;

    @InjectMocks
    private SceneServiceImpl sceneService;

    private FilmProject project;
    private SceneRequest request;

    private final Long projectId = 1L;
    private final String email = "yonetmen@example.com";

    @BeforeEach
    void setUp() {

        project = new FilmProject();
        project.setId(projectId);

        request = new SceneRequest();
        request.setSceneNumber(1);
        request.setTitle("Gizemli Karşılaşma");
        request.setDescription("Tren istasyonunda karşılaşma");
        request.setLocation("Tren istasyonu");
        request.setTimeOfDay(TimeOfDay.NIGHT);
        request.setSceneType(SceneType.EXTERIOR);
        request.setEstimatedDuration(45);
        request.setStatus(SceneStatus.PLANNED);
    }

    @Test
    void gecerliBilgilerleSahneOlusturulmali() {

        when(filmProjectService.getProjectById(projectId, email))
                .thenReturn(project);

        when(sceneRepository.existsByFilmProjectIdAndSceneNumber(
                projectId, 1)).thenReturn(false);

        when(sceneRepository.save(any(Scene.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Scene result = sceneService.createScene(
                projectId, request, email);

        assertNotNull(result);
        assertEquals("Gizemli Karşılaşma", result.getTitle());
        assertEquals(1, result.getSceneNumber());
        assertEquals(45, result.getEstimatedDuration());
        assertEquals(SceneStatus.PLANNED, result.getStatus());
        assertEquals(project, result.getFilmProject());

        verify(sceneRepository).save(any(Scene.class));
    }

    @Test
    void ayniSahneNumarasiReddedilmeli() {

        when(filmProjectService.getProjectById(projectId, email))
                .thenReturn(project);

        when(sceneRepository.existsByFilmProjectIdAndSceneNumber(
                projectId, 1)).thenReturn(true);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> sceneService.createScene(
                        projectId, request, email));

        assertEquals(
                "Bu sahne numarası zaten kullanılmaktadır.",
                exception.getMessage());

        verify(sceneRepository, never()).save(any(Scene.class));
    }

    @Test
    void negatifSahneNumarasiReddedilmeli() {

        request.setSceneNumber(-1);

        when(filmProjectService.getProjectById(projectId, email))
                .thenReturn(project);

        assertThrows(IllegalArgumentException.class,
                () -> sceneService.createScene(
                        projectId, request, email));

        verify(sceneRepository, never()).save(any(Scene.class));
    }

    @Test
    void bosSahneAdiReddedilmeli() {

        request.setTitle(" ");

        when(filmProjectService.getProjectById(projectId, email))
                .thenReturn(project);

        assertThrows(IllegalArgumentException.class,
                () -> sceneService.createScene(
                        projectId, request, email));

        verify(sceneRepository, never()).save(any(Scene.class));
    }

    @Test
    void gecersizCekimSuresiReddedilmeli() {

        request.setEstimatedDuration(0);

        when(filmProjectService.getProjectById(projectId, email))
                .thenReturn(project);

        assertThrows(IllegalArgumentException.class,
                () -> sceneService.createScene(
                        projectId, request, email));

        verify(sceneRepository, never()).save(any(Scene.class));
    }

    @Test
    void sahnelerListelenmeli() {

        Scene scene = Scene.builder()
                .id(1L)
                .sceneNumber(1)
                .title("Gizemli Karşılaşma")
                .build();

        when(sceneRepository
                .findByFilmProjectIdOrderBySceneNumberAsc(projectId))
                .thenReturn(List.of(scene));

        List<Scene> result = sceneService.getScenes(
                projectId, email);

        assertEquals(1, result.size());
        assertEquals("Gizemli Karşılaşma", result.get(0).getTitle());

        verify(filmProjectService).getProjectById(projectId, email);
    }

    @Test
    void bulunamayanSahneHataVermeli() {

        when(sceneRepository.findByIdAndFilmProjectId(99L, projectId))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> sceneService.getSceneById(
                        projectId, 99L, email));

        assertEquals("Sahne bulunamadı.", exception.getMessage());
    }

    @Test
    void sahneGuncellenmeli() {

        Scene scene = Scene.builder()
                .id(1L)
                .sceneNumber(1)
                .title("Eski sahne")
                .build();

        request.setEstimatedDuration(60);
        request.setStatus(SceneStatus.READY);

        when(sceneRepository.findByIdAndFilmProjectId(1L, projectId))
                .thenReturn(Optional.of(scene));

        when(sceneRepository.save(any(Scene.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Scene result = sceneService.updateScene(
                projectId, 1L, request, email);

        assertEquals("Gizemli Karşılaşma", result.getTitle());
        assertEquals(60, result.getEstimatedDuration());
        assertEquals(SceneStatus.READY, result.getStatus());
    }

    @Test
    void sahneSilinmeli() {

        Scene scene = Scene.builder()
                .id(1L)
                .build();

        when(sceneRepository.findByIdAndFilmProjectId(1L, projectId))
                .thenReturn(Optional.of(scene));

        sceneService.deleteScene(projectId, 1L, email);

        verify(sceneRepository).delete(scene);
    }

    @Test
    void yetkisizKullaniciSahneOlusturamamali() {

        when(filmProjectService.getProjectById(projectId, email))
                .thenThrow(new IllegalArgumentException(
                        "Film projesine erişim yetkiniz yok."));

        assertThrows(IllegalArgumentException.class,
                () -> sceneService.createScene(
                        projectId, request, email));

        verifyNoInteractions(sceneRepository);
    }
}