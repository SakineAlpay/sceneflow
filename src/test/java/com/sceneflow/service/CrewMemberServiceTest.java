package com.sceneflow.service;

import com.sceneflow.dto.CrewMemberRequest;
import com.sceneflow.entity.CrewMember;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.enums.CrewDepartment;
import com.sceneflow.enums.CrewStatus;
import com.sceneflow.repository.CrewMemberRepository;
import com.sceneflow.service.impl.CrewMemberServiceImpl;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CrewMemberServiceTest {

    @Mock
    private CrewMemberRepository crewMemberRepository;

    @Mock
    private FilmProjectService filmProjectService;

    private CrewMemberService crewMemberService;

    private ValidatorFactory validatorFactory;

    private FilmProject project;
    private CrewMemberRequest request;
    private CrewMember crewMember;

    private static final Long PROJECT_ID = 1L;
    private static final Long CREW_MEMBER_ID = 10L;
    private static final String EMAIL = "director@example.com";

    @BeforeEach
    void setUp() {

        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        Validator validator = validatorFactory.getValidator();

        crewMemberService = new CrewMemberServiceImpl(
                crewMemberRepository,
                filmProjectService,
                validator
        );

        project = FilmProject.builder()
                .id(PROJECT_ID)
                .title("Test Filmi")
                .build();

        request = new CrewMemberRequest();

        request.setFullName("Ahmet Demir");
        request.setDepartment(CrewDepartment.CAMERA);
        request.setPosition("Görüntü Yönetmeni");
        request.setEmail("ahmet@example.com");
        request.setPhone("05550000000");
        request.setDailyRate(new BigDecimal("8500"));
        request.setStatus(CrewStatus.CONFIRMED);
        request.setNotes("Ana kamera sorumlusu.");

        crewMember = CrewMember.builder()
                .id(CREW_MEMBER_ID)
                .filmProject(project)
                .fullName("Ahmet Demir")
                .department(CrewDepartment.CAMERA)
                .position("Görüntü Yönetmeni")
                .email("ahmet@example.com")
                .phone("05550000000")
                .dailyRate(new BigDecimal("8500"))
                .status(CrewStatus.CONFIRMED)
                .notes("Ana kamera sorumlusu.")
                .build();
    }

    // TEST 1 - Geçerli bilgilerle ekip üyesi oluşturma

    @Test
    void gecerliBilgilerleEkipUyesiOlusturulmali() {

        when(filmProjectService.getProjectById(PROJECT_ID, EMAIL))
                .thenReturn(project);

        when(crewMemberRepository.save(any(CrewMember.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CrewMember result = crewMemberService.createCrewMember(
                PROJECT_ID, request, EMAIL);

        assertNotNull(result);
        assertEquals("Ahmet Demir", result.getFullName());
        assertEquals(CrewDepartment.CAMERA, result.getDepartment());
        assertEquals("Görüntü Yönetmeni", result.getPosition());
        assertEquals(new BigDecimal("8500"), result.getDailyRate());
        assertEquals(CrewStatus.CONFIRMED, result.getStatus());
        assertEquals(project, result.getFilmProject());

        verify(crewMemberRepository).save(any(CrewMember.class));
    }

    // TEST 2 - Boş ad soyad kontrolü

    @Test
    void bosEkipUyesiAdiReddedilmeli() {

        request.setFullName("");

        when(filmProjectService.getProjectById(PROJECT_ID, EMAIL))
                .thenReturn(project);

        assertThrows(IllegalArgumentException.class, () ->
                crewMemberService.createCrewMember(
                        PROJECT_ID, request, EMAIL));

        verify(crewMemberRepository, never())
                .save(any(CrewMember.class));
    }

    // TEST 3 - Departman seçilmemesi

    @Test
    void departmanSecilmedigindeReddedilmeli() {

        request.setDepartment(null);

        when(filmProjectService.getProjectById(PROJECT_ID, EMAIL))
                .thenReturn(project);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class, () ->
                        crewMemberService.createCrewMember(
                                PROJECT_ID, request, EMAIL));

        assertEquals("Departman seçilmelidir.",
                exception.getMessage());

        verify(crewMemberRepository, never())
                .save(any(CrewMember.class));
    }

    // TEST 4 - Boş görev bilgisi

    @Test
    void bosGorevBilgisiReddedilmeli() {

        request.setPosition("");

        when(filmProjectService.getProjectById(PROJECT_ID, EMAIL))
                .thenReturn(project);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class, () ->
                        crewMemberService.createCrewMember(
                                PROJECT_ID, request, EMAIL));

        assertEquals("Görev bilgisi boş bırakılamaz.",
                exception.getMessage());

        verify(crewMemberRepository, never())
                .save(any(CrewMember.class));
    }

    // TEST 5 - Negatif günlük ücret

    @Test
    void negatifGunlukUcretReddedilmeli() {

        request.setDailyRate(new BigDecimal("-500"));

        when(filmProjectService.getProjectById(PROJECT_ID, EMAIL))
                .thenReturn(project);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class, () ->
                        crewMemberService.createCrewMember(
                                PROJECT_ID, request, EMAIL));

        assertEquals("Günlük ücret negatif olamaz.",
                exception.getMessage());

        verify(crewMemberRepository, never())
                .save(any(CrewMember.class));
    }

    // TEST 6 - Geçersiz e-posta

    @Test
    void gecersizEmailReddedilmeli() {

        request.setEmail("gecersiz-email");

        when(filmProjectService.getProjectById(PROJECT_ID, EMAIL))
                .thenReturn(project);

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class, () ->
                        crewMemberService.createCrewMember(
                                PROJECT_ID, request, EMAIL));

        assertEquals("Geçerli bir e-posta adresi giriniz.",
                exception.getMessage());

        verify(crewMemberRepository, never())
                .save(any(CrewMember.class));
    }

    // TEST 7 - Ekip üyelerinin listelenmesi

    @Test
    void ekipUyeleriListelenebilmeli() {

        when(filmProjectService.getProjectById(PROJECT_ID, EMAIL))
                .thenReturn(project);

        when(crewMemberRepository
                .findByFilmProjectIdOrderByFullNameAsc(PROJECT_ID))
                .thenReturn(List.of(crewMember));

        List<CrewMember> result =
                crewMemberService.getCrewMembers(PROJECT_ID, EMAIL);

        assertEquals(1, result.size());
        assertEquals("Ahmet Demir", result.get(0).getFullName());

        verify(crewMemberRepository)
                .findByFilmProjectIdOrderByFullNameAsc(PROJECT_ID);
    }

    // TEST 8 - Ekip üyesi detaylarının getirilmesi

    @Test
    void ekipUyesiIdIleGetirilebilmeli() {

        when(filmProjectService.getProjectById(PROJECT_ID, EMAIL))
                .thenReturn(project);

        when(crewMemberRepository.findByIdAndFilmProjectId(
                CREW_MEMBER_ID, PROJECT_ID))
                .thenReturn(Optional.of(crewMember));

        CrewMember result = crewMemberService.getCrewMemberById(
                PROJECT_ID, CREW_MEMBER_ID, EMAIL);

        assertNotNull(result);
        assertEquals(CREW_MEMBER_ID, result.getId());
        assertEquals("Ahmet Demir", result.getFullName());
    }

    // TEST 9 - Bulunmayan ekip üyesi

    @Test
    void bulunmayanEkipUyesiHataVermeli() {

        when(filmProjectService.getProjectById(PROJECT_ID, EMAIL))
                .thenReturn(project);

        when(crewMemberRepository.findByIdAndFilmProjectId(
                CREW_MEMBER_ID, PROJECT_ID))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception =
                assertThrows(IllegalArgumentException.class, () ->
                        crewMemberService.getCrewMemberById(
                                PROJECT_ID, CREW_MEMBER_ID, EMAIL));

        assertEquals("Ekip üyesi bulunamadı.",
                exception.getMessage());
    }

    // TEST 10 - Ekip üyesinin güncellenmesi

    @Test
    void ekipUyesiGuncellenebilmeli() {

        request.setDepartment(CrewDepartment.DIRECTION);
        request.setPosition("Yönetmen Yardımcısı");
        request.setDailyRate(new BigDecimal("10000"));
        request.setStatus(CrewStatus.PLANNED);

        when(filmProjectService.getProjectById(PROJECT_ID, EMAIL))
                .thenReturn(project);

        when(crewMemberRepository.findByIdAndFilmProjectId(
                CREW_MEMBER_ID, PROJECT_ID))
                .thenReturn(Optional.of(crewMember));

        when(crewMemberRepository.save(crewMember))
                .thenReturn(crewMember);

        CrewMember result = crewMemberService.updateCrewMember(
                PROJECT_ID, CREW_MEMBER_ID, request, EMAIL);

        assertEquals(CrewDepartment.DIRECTION,
                result.getDepartment());

        assertEquals("Yönetmen Yardımcısı",
                result.getPosition());

        assertEquals(new BigDecimal("10000"),
                result.getDailyRate());

        assertEquals(CrewStatus.PLANNED,
                result.getStatus());

        verify(crewMemberRepository).save(crewMember);
    }

    // TEST 11 - Ekip üyesinin silinmesi

    @Test
    void ekipUyesiSilinebilmeli() {

        when(filmProjectService.getProjectById(PROJECT_ID, EMAIL))
                .thenReturn(project);

        when(crewMemberRepository.findByIdAndFilmProjectId(
                CREW_MEMBER_ID, PROJECT_ID))
                .thenReturn(Optional.of(crewMember));

        crewMemberService.deleteCrewMember(
                PROJECT_ID, CREW_MEMBER_ID, EMAIL);

        verify(crewMemberRepository).delete(crewMember);
    }

    // TEST 12 - Yetkisiz kullanıcının işlem yapamaması

    @Test
    void yetkisizKullaniciEkipUyesiEkleyememeli() {

        when(filmProjectService.getProjectById(PROJECT_ID, EMAIL))
                .thenThrow(new IllegalArgumentException(
                        "Film projesine erişim yetkiniz yok."));

        assertThrows(IllegalArgumentException.class, () ->
                crewMemberService.createCrewMember(
                        PROJECT_ID, request, EMAIL));

        verifyNoInteractions(crewMemberRepository);
    }

    @AfterEach
    void tearDown() {

        if (validatorFactory != null) {
            validatorFactory.close();
        }
    }
}