package com.sceneflow.integration;

import com.sceneflow.TestcontainersConfiguration;
import com.sceneflow.dto.SceneRequest;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.entity.Scene;
import com.sceneflow.entity.User;
import com.sceneflow.enums.*;
import com.sceneflow.repository.FilmProjectRepository;
import com.sceneflow.repository.SceneRepository;
import com.sceneflow.repository.UserRepository;
import com.sceneflow.service.SceneService;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class SceneIntegrationTest {

    @Autowired
    private SceneService sceneService;

    @Autowired
    private SceneRepository sceneRepository;

    @Autowired
    private FilmProjectRepository filmProjectRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private FilmProject project;
    private SceneRequest request;

    private final String email = "integration@example.com";

    @BeforeEach
    void setUp() {

        User director = User.builder()
                .fullName("Test Yönetmen")
                .email(email)
                .password("test-only")
                .role(Role.DIRECTOR)
                .active(true)
                .build();

        director = userRepository.save(director);

        project = FilmProject.builder()
                .title("Test Film Projesi")
                .genre("Dram")
                .filmType("Uzun Metraj")
                .description("Entegrasyon testi için film projesi")
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(30))
                .totalBudget(new BigDecimal("50000"))
                .status(ProjectStatus.PRE_PRODUCTION)
                .director(director)
                .build();

        project = filmProjectRepository.saveAndFlush(project);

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
    void sahneVeritabaninaKaydedilmeli() {

        Scene savedScene = sceneService.createScene(
                project.getId(), request, email);

        Long sceneId = savedScene.getId();

        entityManager.flush();
        entityManager.clear();

        Scene result = sceneRepository.findById(sceneId)
                .orElseThrow();

        assertNotNull(result.getId());
        assertEquals("Gizemli Karşılaşma", result.getTitle());
        assertEquals(45, result.getEstimatedDuration());
        assertEquals(project.getId(),
                result.getFilmProject().getId());
        assertNotNull(result.getCreatedAt());
    }

    @Test
    void sahnelerVeritabanindanListelenmeli() {

        sceneService.createScene(
                project.getId(), request, email);

        request.setSceneNumber(2);
        request.setTitle("İkinci Sahne");

        sceneService.createScene(
                project.getId(), request, email);

        entityManager.flush();
        entityManager.clear();

        List<Scene> scenes = sceneService.getScenes(
                project.getId(), email);

        assertEquals(2, scenes.size());
        assertEquals(1, scenes.get(0).getSceneNumber());
        assertEquals(2, scenes.get(1).getSceneNumber());
    }

    @Test
    void ayniSahneNumarasiReddedilmeli() {

        sceneService.createScene(
                project.getId(), request, email);

        assertThrows(
                IllegalArgumentException.class,
                () -> sceneService.createScene(
                        project.getId(), request, email));
    }

    @Test
    void sahneVeritabanindaGuncellenmeli() {

        Scene scene = sceneService.createScene(
                project.getId(), request, email);

        Long sceneId = scene.getId();

        request.setTitle("Güncellenmiş Sahne");
        request.setEstimatedDuration(60);
        request.setStatus(SceneStatus.READY);

        sceneService.updateScene(
                project.getId(),
                sceneId,
                request,
                email);

        entityManager.flush();
        entityManager.clear();

        Scene updated = sceneRepository.findById(sceneId)
                .orElseThrow();

        assertEquals("Güncellenmiş Sahne", updated.getTitle());
        assertEquals(60, updated.getEstimatedDuration());
        assertEquals(SceneStatus.READY, updated.getStatus());
    }

    @Test
    void sahneVeritabanindanSilinmeli() {

        Scene scene = sceneService.createScene(
                project.getId(), request, email);

        Long sceneId = scene.getId();

        sceneService.deleteScene(
                project.getId(),
                sceneId,
                email);

        entityManager.flush();
        entityManager.clear();

        assertFalse(sceneRepository.existsById(sceneId));
    }
}