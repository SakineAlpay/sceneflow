package com.sceneflow.service;

import com.sceneflow.dto.ShootingScheduleRequest;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.entity.Scene;
import com.sceneflow.entity.ShootingSchedule;
import com.sceneflow.enums.ShootingStatus;
import com.sceneflow.repository.ShootingScheduleRepository;
import com.sceneflow.service.impl.ShootingScheduleServiceImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShootingScheduleServiceTest {

    @Mock
    private ShootingScheduleRepository scheduleRepository;

    @Mock
    private FilmProjectService filmProjectService;

    @Mock
    private SceneService sceneService;

    @InjectMocks
    private ShootingScheduleServiceImpl scheduleService;

    private FilmProject project;
    private Scene scene;
    private ShootingScheduleRequest request;
    private ShootingSchedule schedule;

    private final Long projectId = 1L;
    private final Long sceneId = 2L;
    private final Long scheduleId = 3L;

    private final String email = "yonetmen@example.com";

    private final List<ShootingStatus> excludedStatuses = List.of(
            ShootingStatus.CANCELLED,
            ShootingStatus.POSTPONED
    );

    @BeforeEach
    void setUp() {

        project = FilmProject.builder()
                .id(projectId)
                .title("Test Filmi")
                .startDate(LocalDate.of(2027, 1, 1))
                .endDate(LocalDate.of(2027, 1, 31))
                .build();

        scene = Scene.builder()
                .id(sceneId)
                .filmProject(project)
                .sceneNumber(1)
                .title("Gizemli Karşılaşma")
                .build();

        request = new ShootingScheduleRequest();

        request.setSceneId(sceneId);
        request.setStartAt(LocalDateTime.of(2027, 1, 5, 10, 0));
        request.setEndAt(LocalDateTime.of(2027, 1, 5, 15, 0));
        request.setStatus(ShootingStatus.PLANNED);
        request.setNotes("Kamera ve ışık hazırlıkları.");

        schedule = ShootingSchedule.builder()
                .id(scheduleId)
                .scene(scene)
                .startAt(request.getStartAt())
                .endAt(request.getEndAt())
                .status(ShootingStatus.PLANNED)
                .notes(request.getNotes())
                .build();
    }

    // TEST 1 - Başarılı çekim oluşturma

    @Test
    void gecerliBilgilerleCekimOlusturulmali() {

        stubProject();

        when(sceneService.getSceneById(projectId, sceneId, email))
                .thenReturn(scene);

        when(scheduleRepository.save(any(ShootingSchedule.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ShootingSchedule result = scheduleService.createSchedule(
                projectId, request, email);

        assertNotNull(result);
        assertEquals(scene, result.getScene());
        assertEquals(request.getStartAt(), result.getStartAt());
        assertEquals(request.getEndAt(), result.getEndAt());
        assertEquals(ShootingStatus.PLANNED, result.getStatus());
        assertEquals(request.getNotes(), result.getNotes());

        verify(scheduleRepository).save(any(ShootingSchedule.class));
    }

    // TEST 2 - Sahne seçilmediğinde

    @Test
    void sahneSecilmedigindeHataVermeli() {

        stubProject();

        request.setSceneId(null);

        assertThrows(IllegalArgumentException.class,
                () -> scheduleService.createSchedule(
                        projectId, request, email));

        verify(scheduleRepository, never())
                .save(any(ShootingSchedule.class));
    }

    // TEST 3 - Başlangıç zamanı boş olduğunda

    @Test
    void bosBaslangicZamaniReddedilmeli() {

        stubProject();

        request.setStartAt(null);

        assertThrows(IllegalArgumentException.class,
                () -> scheduleService.createSchedule(
                        projectId, request, email));

        verify(scheduleRepository, never())
                .save(any(ShootingSchedule.class));
    }

    // TEST 4 - Bitiş zamanı başlangıçtan önce olduğunda

    @Test
    void gecersizBitisZamaniReddedilmeli() {

        stubProject();

        request.setEndAt(request.getStartAt().minusHours(1));

        assertThrows(IllegalArgumentException.class,
                () -> scheduleService.createSchedule(
                        projectId, request, email));

        verify(scheduleRepository, never())
                .save(any(ShootingSchedule.class));
    }

    // TEST 5 - Başlangıç ve bitiş zamanları eşit olduğunda

    @Test
    void esitBaslangicVeBitisZamaniReddedilmeli() {

        stubProject();

        request.setEndAt(request.getStartAt());

        assertThrows(IllegalArgumentException.class,
                () -> scheduleService.createSchedule(
                        projectId, request, email));

        verify(scheduleRepository, never())
                .save(any(ShootingSchedule.class));
    }

    // TEST 6 - Proje başlangıcından önce çekim

    @Test
    void projeBaslangicindanOnceCekimReddedilmeli() {

        stubProject();

        request.setStartAt(LocalDateTime.of(2026, 12, 30, 10, 0));
        request.setEndAt(LocalDateTime.of(2026, 12, 30, 15, 0));

        assertThrows(IllegalArgumentException.class,
                () -> scheduleService.createSchedule(
                        projectId, request, email));

        verify(scheduleRepository, never())
                .save(any(ShootingSchedule.class));
    }

    // TEST 7 - Proje bitişinden sonra çekim

    @Test
    void projeBitisindenSonraCekimReddedilmeli() {

        stubProject();

        request.setEndAt(LocalDateTime.of(2027, 2, 1, 15, 0));

        assertThrows(IllegalArgumentException.class,
                () -> scheduleService.createSchedule(
                        projectId, request, email));

        verify(scheduleRepository, never())
                .save(any(ShootingSchedule.class));
    }

    // TEST 8 - Çakışan çekim planı

    @Test
    void cakisanCekimPlaniReddedilmeli() {

        stubProject();

        when(scheduleRepository.countOverlappingSchedules(
                projectId,
                request.getStartAt(),
                request.getEndAt(),
                excludedStatuses,
                null
        )).thenReturn(1L);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> scheduleService.createSchedule(
                        projectId, request, email));

        assertEquals(
                "Belirtilen zaman aralığında başka bir çekim bulunmaktadır.",
                exception.getMessage());

        verify(scheduleRepository, never())
                .save(any(ShootingSchedule.class));
    }

    // TEST 9 - Çekim durumu boş olduğunda

    @Test
    void bosCekimDurumuReddedilmeli() {

        stubProject();

        request.setStatus(null);

        assertThrows(IllegalArgumentException.class,
                () -> scheduleService.createSchedule(
                        projectId, request, email));

        verify(scheduleRepository, never())
                .save(any(ShootingSchedule.class));
    }

    // TEST 10 - Uzun çekim notları

    @Test
    void uzunCekimNotlariReddedilmeli() {

        stubProject();

        request.setNotes("A".repeat(2001));

        assertThrows(IllegalArgumentException.class,
                () -> scheduleService.createSchedule(
                        projectId, request, email));

        verify(scheduleRepository, never())
                .save(any(ShootingSchedule.class));
    }

    // TEST 11 - Çekim planlarının listelenmesi

    @Test
    void cekimPlanlariListelenmeli() {

        when(scheduleRepository
                .findByScene_FilmProject_IdOrderByStartAtAsc(projectId))
                .thenReturn(List.of(schedule));

        List<ShootingSchedule> result =
                scheduleService.getSchedules(projectId, email);

        assertEquals(1, result.size());
        assertEquals(scheduleId, result.get(0).getId());

        verify(filmProjectService).getProjectById(projectId, email);
    }

    // TEST 12 - Olmayan çekim planı

    @Test
    void bulunamayanCekimPlaniHataVermeli() {

        when(scheduleRepository.findByIdAndScene_FilmProject_Id(
                99L, projectId))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> scheduleService.getScheduleById(
                        projectId, 99L, email));
    }

    // TEST 13 - Çekim planı güncelleme

    @Test
    void cekimPlaniGuncellenmeli() {

        stubProject();

        when(scheduleRepository.findByIdAndScene_FilmProject_Id(
                scheduleId, projectId))
                .thenReturn(Optional.of(schedule));

        when(sceneService.getSceneById(projectId, sceneId, email))
                .thenReturn(scene);

        when(scheduleRepository.save(any(ShootingSchedule.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        request.setStatus(ShootingStatus.COMPLETED);
        request.setNotes("Çekim tamamlandı.");

        ShootingSchedule result = scheduleService.updateSchedule(
                projectId, scheduleId, request, email);

        assertEquals(ShootingStatus.COMPLETED, result.getStatus());
        assertEquals("Çekim tamamlandı.", result.getNotes());

        verify(scheduleRepository).countOverlappingSchedules(
                projectId,
                request.getStartAt(),
                request.getEndAt(),
                excludedStatuses,
                scheduleId);

        verify(scheduleRepository).save(schedule);
    }

    // TEST 14 - İptal edilen çekimde çakışma kontrolü

    @Test
    void iptalEdilenCekimCakismaKontroluneGirmemeli() {

        stubProject();

        request.setStatus(ShootingStatus.CANCELLED);

        when(sceneService.getSceneById(projectId, sceneId, email))
                .thenReturn(scene);

        when(scheduleRepository.save(any(ShootingSchedule.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ShootingSchedule result = scheduleService.createSchedule(
                projectId, request, email);

        assertEquals(ShootingStatus.CANCELLED, result.getStatus());

        verify(scheduleRepository, never()).countOverlappingSchedules(
                anyLong(), any(), any(), anyList(), any());
    }

    // TEST 15 - Çekim planının silinmesi

    @Test
    void cekimPlaniSilinmeli() {

        when(scheduleRepository.findByIdAndScene_FilmProject_Id(
                scheduleId, projectId))
                .thenReturn(Optional.of(schedule));

        scheduleService.deleteSchedule(
                projectId, scheduleId, email);

        verify(scheduleRepository).delete(schedule);
    }

    private void stubProject() {

        when(filmProjectService.getProjectById(projectId, email))
                .thenReturn(project);
    }
}