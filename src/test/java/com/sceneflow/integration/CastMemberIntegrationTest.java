package com.sceneflow.integration;

import com.sceneflow.TestcontainersConfiguration;
import com.sceneflow.dto.CastMemberRequest;
import com.sceneflow.entity.CastMember;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.entity.User;
import com.sceneflow.enums.CastStatus;
import com.sceneflow.enums.ProjectStatus;
import com.sceneflow.enums.Role;
import com.sceneflow.repository.CastMemberRepository;
import com.sceneflow.repository.FilmProjectRepository;
import com.sceneflow.repository.UserRepository;
import com.sceneflow.service.CastMemberService;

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
class CastMemberIntegrationTest {

    @Autowired
    private CastMemberService castMemberService;

    @Autowired
    private CastMemberRepository castMemberRepository;

    @Autowired
    private FilmProjectRepository filmProjectRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private FilmProject project;
    private CastMemberRequest request;

    private final String email = "cast-integration@example.com";

    @BeforeEach
    void setUp() {

        User director = User.builder()
                .fullName("Test Yönetmen")
                .email(email)
                .password("test-only")
                .role(Role.DIRECTOR)
                .active(true)
                .build();

        director = userRepository.saveAndFlush(director);

        project = FilmProject.builder()
                .title("Oyuncu Test Filmi")
                .genre("Dram")
                .filmType("Uzun Metraj")
                .description("Oyuncu entegrasyon testi")
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(30))
                .totalBudget(new BigDecimal("100000"))
                .status(ProjectStatus.PRE_PRODUCTION)
                .director(director)
                .build();

        project = filmProjectRepository.saveAndFlush(project);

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
    void oyuncuVeritabaninaKaydedilmeli() {

        CastMember member = castMemberService.createCastMember(
                project.getId(), request, email);

        Long memberId = member.getId();

        entityManager.flush();
        entityManager.clear();

        CastMember result = castMemberRepository
                .findById(memberId)
                .orElseThrow();

        assertNotNull(result.getId());
        assertEquals("Elif Yılmaz", result.getFullName());
        assertEquals("Zeynep", result.getCharacterName());
        assertEquals(new BigDecimal("7500.00"),
                result.getDailyRate());

        assertEquals(project.getId(),
                result.getFilmProject().getId());

        assertNotNull(result.getCreatedAt());
    }

    @Test
    void oyuncularAlfabetikListelenmeli() {

        request.setFullName("Zeynep Kaya");

        castMemberService.createCastMember(
                project.getId(), request, email);

        request.setFullName("Ayşe Demir");

        castMemberService.createCastMember(
                project.getId(), request, email);

        entityManager.flush();
        entityManager.clear();

        List<CastMember> members =
                castMemberService.getCastMembers(
                        project.getId(), email);

        assertEquals(2, members.size());
        assertEquals("Ayşe Demir", members.get(0).getFullName());
        assertEquals("Zeynep Kaya", members.get(1).getFullName());
    }

    @Test
    void oyuncuVeritabanindaGuncellenmeli() {

        CastMember member = castMemberService.createCastMember(
                project.getId(), request, email);

        Long memberId = member.getId();

        request.setCharacterName("Deniz");
        request.setDailyRate(new BigDecimal("10000"));
        request.setStatus(CastStatus.PLANNED);

        castMemberService.updateCastMember(
                project.getId(), memberId, request, email);

        entityManager.flush();
        entityManager.clear();

        CastMember updated = castMemberRepository
                .findById(memberId)
                .orElseThrow();

        assertEquals("Deniz", updated.getCharacterName());

        assertEquals(new BigDecimal("10000.00"),
                updated.getDailyRate());

        assertEquals(CastStatus.PLANNED, updated.getStatus());
    }

    @Test
    void oyuncuVeritabanindanSilinmeli() {

        CastMember member = castMemberService.createCastMember(
                project.getId(), request, email);

        Long memberId = member.getId();

        castMemberService.deleteCastMember(
                project.getId(), memberId, email);

        entityManager.flush();
        entityManager.clear();

        assertFalse(castMemberRepository.existsById(memberId));
    }

    @Test
    void negatifUcretliOyuncuKaydedilmemeli() {

        request.setDailyRate(new BigDecimal("-500"));

        assertThrows(IllegalArgumentException.class,
                () -> castMemberService.createCastMember(
                        project.getId(), request, email));

        assertEquals(0L,
                castMemberRepository.countByFilmProjectId(
                        project.getId()));
    }

    @Test
    void yetkisizKullaniciOyunculariGorememeli() {

        User otherDirector = User.builder()
                .fullName("Diğer Yönetmen")
                .email("other@example.com")
                .password("test-only")
                .role(Role.DIRECTOR)
                .active(true)
                .build();

        userRepository.saveAndFlush(otherDirector);

        castMemberService.createCastMember(
                project.getId(), request, email);

        assertThrows(IllegalArgumentException.class,
                () -> castMemberService.getCastMembers(
                        project.getId(), "other@example.com"));
    }
}