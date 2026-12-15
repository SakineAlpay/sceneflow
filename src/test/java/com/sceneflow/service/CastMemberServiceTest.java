package com.sceneflow.service;


import com.sceneflow.dto.CastMemberRequest;
import com.sceneflow.entity.CastMember;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.enums.CastStatus;
import com.sceneflow.repository.CastMemberRepository;
import com.sceneflow.service.impl.CastMemberServiceImpl;

import jakarta.validation.Validation;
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
class CastMemberServiceTest {

    @Mock
    private CastMemberRepository castMemberRepository;

    @Mock
    private FilmProjectService filmProjectService;

    private CastMemberServiceImpl castMemberService;
    private ValidatorFactory validatorFactory;

    private FilmProject project;
    private CastMemberRequest request;

    private final Long projectId = 1L;
    private final String email = "yonetmen@example.com";

    @BeforeEach
    void setUp() {

        validatorFactory =
                Validation.buildDefaultValidatorFactory();

        castMemberService = new CastMemberServiceImpl(
                castMemberRepository,
                filmProjectService,
                validatorFactory.getValidator());

        project = new FilmProject();
        project.setId(projectId);

        request = new CastMemberRequest();
        request.setFullName("Elif Yılmaz");
        request.setCharacterName("Zeynep");
        request.setEmail("elif@example.com");
        request.setPhone("05550000000");
        request.setDailyRate(new BigDecimal("7500"));
        request.setStatus(CastStatus.CONFIRMED);
        request.setNotes("Başrol oyuncusu.");
    }

    @Test
    void gecerliBilgilerleOyuncuEklenmeli() {

        when(filmProjectService.getProjectById(projectId, email))
                .thenReturn(project);

        when(castMemberRepository.save(any(CastMember.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CastMember result = castMemberService.createCastMember(
                projectId, request, email);

        assertNotNull(result);
        assertEquals("Elif Yılmaz", result.getFullName());
        assertEquals("Zeynep", result.getCharacterName());
        assertEquals(new BigDecimal("7500"), result.getDailyRate());
        assertEquals(CastStatus.CONFIRMED, result.getStatus());
        assertEquals(project, result.getFilmProject());

        verify(castMemberRepository).save(any(CastMember.class));
    }

    @Test
    void bosOyuncuAdiReddedilmeli() {

        request.setFullName(" ");

        when(filmProjectService.getProjectById(projectId, email))
                .thenReturn(project);

        assertThrows(IllegalArgumentException.class,
                () -> castMemberService.createCastMember(
                        projectId, request, email));

        verify(castMemberRepository, never())
                .save(any(CastMember.class));
    }

    @Test
    void bosKarakterAdiReddedilmeli() {

        request.setCharacterName("");

        when(filmProjectService.getProjectById(projectId, email))
                .thenReturn(project);

        assertThrows(IllegalArgumentException.class,
                () -> castMemberService.createCastMember(
                        projectId, request, email));

        verify(castMemberRepository, never())
                .save(any(CastMember.class));
    }

    @Test
    void negatifGunlukUcretReddedilmeli() {

        request.setDailyRate(new BigDecimal("-100"));

        when(filmProjectService.getProjectById(projectId, email))
                .thenReturn(project);

        assertThrows(IllegalArgumentException.class,
                () -> castMemberService.createCastMember(
                        projectId, request, email));

        verify(castMemberRepository, never())
                .save(any(CastMember.class));
    }

    @Test
    void sifirGunlukUcretKabulEdilmeli() {

        request.setDailyRate(BigDecimal.ZERO);

        when(filmProjectService.getProjectById(projectId, email))
                .thenReturn(project);

        when(castMemberRepository.save(any(CastMember.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CastMember result = castMemberService.createCastMember(
                projectId, request, email);

        assertEquals(BigDecimal.ZERO, result.getDailyRate());
    }

    @Test
    void gecersizEmailReddedilmeli() {

        request.setEmail("gecersiz-email");

        when(filmProjectService.getProjectById(projectId, email))
                .thenReturn(project);

        assertThrows(IllegalArgumentException.class,
                () -> castMemberService.createCastMember(
                        projectId, request, email));

        verify(castMemberRepository, never())
                .save(any(CastMember.class));
    }

    @Test
    void istegeBagliAlanlarBosBirakilabilmeli() {

        request.setEmail("");
        request.setPhone("");
        request.setNotes("");

        when(filmProjectService.getProjectById(projectId, email))
                .thenReturn(project);

        when(castMemberRepository.save(any(CastMember.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CastMember result = castMemberService.createCastMember(
                projectId, request, email);

        assertNull(result.getEmail());
        assertNull(result.getPhone());
        assertNull(result.getNotes());
    }

    @Test
    void oyuncularListelenmeli() {

        CastMember member = CastMember.builder()
                .id(1L)
                .fullName("Elif Yılmaz")
                .build();

        when(castMemberRepository
                .findByFilmProjectIdOrderByFullNameAsc(projectId))
                .thenReturn(List.of(member));

        List<CastMember> result =
                castMemberService.getCastMembers(projectId, email);

        assertEquals(1, result.size());
        assertEquals("Elif Yılmaz", result.get(0).getFullName());

        verify(filmProjectService).getProjectById(projectId, email);
    }

    @Test
    void bulunamayanOyuncuHataVermeli() {

        when(castMemberRepository
                .findByIdAndFilmProjectId(99L, projectId))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> castMemberService.getCastMemberById(
                        projectId, 99L, email));

        assertEquals("Oyuncu bulunamadı.", exception.getMessage());
    }

    @Test
    void oyuncuBilgileriGuncellenmeli() {

        CastMember member = CastMember.builder()
                .id(1L)
                .fullName("Eski İsim")
                .build();

        request.setDailyRate(new BigDecimal("10000"));

        when(castMemberRepository
                .findByIdAndFilmProjectId(1L, projectId))
                .thenReturn(Optional.of(member));

        when(castMemberRepository.save(any(CastMember.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CastMember result = castMemberService.updateCastMember(
                projectId, 1L, request, email);

        assertEquals("Elif Yılmaz", result.getFullName());
        assertEquals(new BigDecimal("10000"), result.getDailyRate());
        assertEquals(CastStatus.CONFIRMED, result.getStatus());
    }

    @Test
    void oyuncuSilinmeli() {

        CastMember member = CastMember.builder()
                .id(1L)
                .build();

        when(castMemberRepository
                .findByIdAndFilmProjectId(1L, projectId))
                .thenReturn(Optional.of(member));

        castMemberService.deleteCastMember(projectId, 1L, email);

        verify(castMemberRepository).delete(member);
    }

    @Test
    void yetkisizKullaniciOyuncuEkleyememeli() {

        when(filmProjectService.getProjectById(projectId, email))
                .thenThrow(new IllegalArgumentException(
                        "Film projesine erişim yetkiniz yok."));

        assertThrows(IllegalArgumentException.class,
                () -> castMemberService.createCastMember(
                        projectId, request, email));

        verifyNoInteractions(castMemberRepository);
    }

    @AfterEach
    void tearDown() {
        validatorFactory.close();
    }
}