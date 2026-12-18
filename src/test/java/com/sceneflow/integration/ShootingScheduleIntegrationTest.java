package com.sceneflow.integration;

import com.sceneflow.TestcontainersConfiguration;
import com.sceneflow.dto.ShootingScheduleRequest;
import com.sceneflow.entity.*;
import com.sceneflow.enums.*;
import com.sceneflow.repository.*;
import com.sceneflow.service.ShootingScheduleService;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class ShootingScheduleIntegrationTest {

    @Autowired
    private ShootingScheduleService scheduleService;

    @Autowired
    private ShootingScheduleRepository scheduleRepository;

    @Autowired
    private FilmProjectRepository filmProjectRepository;

    @Autowired
    private SceneRepository sceneRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EntityManager entityManager;

    private Long projectId;
    private Long sceneId;

    private Long otherProjectId;
    private Long otherSceneId;

    private String directorEmail;
    private String otherDirectorEmail;

    private LocalDate shootingDate;

    private ShootingScheduleRequest request;

    @BeforeEach
    void setUp() {

        directorEmail = UUID.randomUUID() + "@example.com";
        otherDirectorEmail = UUID.randomUUID() + "@example.com";

        shootingDate = LocalDate.now().plusDays(5);

        User director = createDirector(directorEmail);
        User otherDirector = createDirector(otherDirectorEmail);

        FilmProject project = createProject(director);
        FilmProject otherProject = createProject(otherDirector);

        projectId = project.getId();
        otherProjectId = otherProject.getId();

        Scene scene = createScene(project);
        Scene otherScene = createScene(otherProject);

        sceneId = scene.getId();
        otherSceneId = otherScene.getId();

        request = createRequest(sceneId, 10, 12);
    }

    // TEST 1 - Veritabanına çekim planı kaydetme

    @Test
    void cekimPlaniVeritabaninaKaydedilmeli() {

        ShootingSchedule saved = scheduleService.createSchedule(
                projectId, request, directorEmail);

        scheduleRepository.flush();
        entityManager.clear();

        assertNotNull(saved.getId());

        ShootingSchedule found = scheduleRepository
                .findById(saved.getId())
                .orElseThrow();

        assertEquals(sceneId, found.getScene().getId());
        assertEquals(request.getStartAt(), found.getStartAt());
        assertEquals(request.getEndAt(), found.getEndAt());
        assertEquals(ShootingStatus.PLANNED, found.getStatus());

        assertEquals("Çekim hazırlıkları tamamlanacak.",
                found.getNotes());
    }

    // TEST 2 - Çekim planlarının tarih sırasıyla listelenmesi

    @Test
    void cekimPlanlariTarihSirasiylaListelenmeli() {

        ShootingScheduleRequest firstRequest =
                createRequest(sceneId, 14, 16);

        ShootingScheduleRequest secondRequest =
                createRequest(sceneId, 8, 10);

        scheduleService.createSchedule(
                projectId, firstRequest, directorEmail);

        scheduleService.createSchedule(
                projectId, secondRequest, directorEmail);

        List<ShootingSchedule> result =
                scheduleService.getSchedules(projectId, directorEmail);

        assertEquals(2, result.size());
        assertEquals(secondRequest.getStartAt(), result.get(0).getStartAt());
        assertEquals(firstRequest.getStartAt(), result.get(1).getStartAt());
    }

    // TEST 3 - Çakışan çekim planı engellenmeli

    @Test
    void cakisanCekimPlaniKaydedilmemeli() {

        scheduleService.createSchedule(
                projectId, request, directorEmail);

        ShootingScheduleRequest overlappingRequest =
                createRequest(sceneId, 11, 13);

        assertThrows(
                IllegalArgumentException.class,
                () -> scheduleService.createSchedule(
                        projectId, overlappingRequest, directorEmail));
    }

    // TEST 4 - Ardışık çekimlere izin verilmeli

    @Test
    void ardisikCekimPlanlariKaydedilmeli() {

        scheduleService.createSchedule(
                projectId, request, directorEmail);

        ShootingScheduleRequest nextRequest =
                createRequest(sceneId, 12, 14);

        scheduleService.createSchedule(
                projectId, nextRequest, directorEmail);

        assertEquals(2,
                scheduleService.getSchedules(
                        projectId, directorEmail).size());
    }

    // TEST 5 - İptal edilen çekim yeni çekimi engellememeli

    @Test
    void iptalEdilenCekimYeniPlaniEngellememeli() {

        request.setStatus(ShootingStatus.CANCELLED);

        scheduleService.createSchedule(
                projectId, request, directorEmail);

        ShootingScheduleRequest newRequest =
                createRequest(sceneId, 10, 12);

        ShootingSchedule saved = scheduleService.createSchedule(
                projectId, newRequest, directorEmail);

        assertNotNull(saved.getId());
        assertEquals(ShootingStatus.PLANNED, saved.getStatus());

        assertEquals(2,
                scheduleService.getSchedules(
                        projectId, directorEmail).size());
    }

    // TEST 6 - Çekim planının güncellenmesi

    @Test
    void cekimPlaniVeritabanindaGuncellenmeli() {

        ShootingSchedule saved = scheduleService.createSchedule(
                projectId, request, directorEmail);

        request.setStatus(ShootingStatus.COMPLETED);
        request.setNotes("Çekim başarıyla tamamlandı.");

        scheduleService.updateSchedule(
                projectId, saved.getId(), request, directorEmail);

        scheduleRepository.flush();
        entityManager.clear();

        ShootingSchedule updated = scheduleRepository
                .findById(saved.getId())
                .orElseThrow();

        assertEquals(ShootingStatus.COMPLETED, updated.getStatus());
        assertEquals("Çekim başarıyla tamamlandı.", updated.getNotes());
    }

    // TEST 7 - Çekim planının silinmesi

    @Test
    void cekimPlaniVeritabanindanSilinmeli() {

        ShootingSchedule saved = scheduleService.createSchedule(
                projectId, request, directorEmail);

        Long scheduleId = saved.getId();

        scheduleService.deleteSchedule(
                projectId, scheduleId, directorEmail);

        scheduleRepository.flush();
        entityManager.clear();

        assertFalse(scheduleRepository.existsById(scheduleId));
    }

    // TEST 8 - Başka yönetmenin projesine erişim

    @Test
    void baskaYonetmenCekimPlanlariniGorememeli() {

        scheduleService.createSchedule(
                projectId, request, directorEmail);

        assertThrows(
                IllegalArgumentException.class,
                () -> scheduleService.getSchedules(
                        projectId, otherDirectorEmail));
    }

    // TEST 9 - Başka projeye ait sahneyi seçme

    @Test
    void baskaProjeyeAitSahnePlanlanamamali() {

        request.setSceneId(otherSceneId);

        assertThrows(
                IllegalArgumentException.class,
                () -> scheduleService.createSchedule(
                        projectId, request, directorEmail));
    }

    // TEST 10 - Farklı projelerde eş zamanlı çekim

    @Test
    void farkliProjelerdeAyniZamandaCekimYapilabilmeli() {

        scheduleService.createSchedule(
                projectId, request, directorEmail);

        ShootingScheduleRequest otherRequest =
                createRequest(otherSceneId, 10, 12);

        ShootingSchedule saved = scheduleService.createSchedule(
                otherProjectId, otherRequest, otherDirectorEmail);

        assertNotNull(saved.getId());

        assertEquals(1, scheduleService.getSchedules(
                projectId, directorEmail).size());

        assertEquals(1, scheduleService.getSchedules(
                otherProjectId, otherDirectorEmail).size());
    }

    // Yardımcı metotlar

    private User createDirector(String email) {

        User director = User.builder()
                .fullName("Test Yönetmeni")
                .email(email)
                .password(passwordEncoder.encode("Test1234"))
                .role(Role.DIRECTOR)
                .active(true)
                .build();

        return userRepository.saveAndFlush(director);
    }

    private FilmProject createProject(User director) {

        FilmProject project = FilmProject.builder()
                .title("Çekim Takvimi Test Filmi")
                .genre("Dram")
                .filmType("Uzun Metraj")
                .description("Integration test film projesi")
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(30))
                .totalBudget(new BigDecimal("100000"))
                .status(ProjectStatus.PRE_PRODUCTION)
                .director(director)
                .build();

        return filmProjectRepository.saveAndFlush(project);
    }

    private Scene createScene(FilmProject project) {

        Scene scene = Scene.builder()
                .filmProject(project)
                .sceneNumber(1)
                .title("Gizemli Karşılaşma")
                .description("İki karakterin karşılaşması.")
                .location("Tren istasyonu")
                .timeOfDay(TimeOfDay.DAY)
                .sceneType(SceneType.EXTERIOR)
                .estimatedDuration(120)
                .status(SceneStatus.PLANNED)
                .build();

        return sceneRepository.saveAndFlush(scene);
    }

    private ShootingScheduleRequest createRequest(
            Long sceneId, int startHour, int endHour) {

        ShootingScheduleRequest newRequest =
                new ShootingScheduleRequest();

        newRequest.setSceneId(sceneId);

        newRequest.setStartAt(
                shootingDate.atTime(startHour, 0));

        newRequest.setEndAt(
                shootingDate.atTime(endHour, 0));

        newRequest.setStatus(ShootingStatus.PLANNED);
        newRequest.setNotes("Çekim hazırlıkları tamamlanacak.");

        return newRequest;
    }
}