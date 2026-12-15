package com.sceneflow.integration;

import com.sceneflow.TestcontainersConfiguration;
import com.sceneflow.dto.CrewMemberRequest;
import com.sceneflow.entity.CrewMember;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.entity.User;
import com.sceneflow.enums.CrewDepartment;
import com.sceneflow.enums.CrewStatus;
import com.sceneflow.enums.ProjectStatus;
import com.sceneflow.enums.Role;
import com.sceneflow.repository.CrewMemberRepository;
import com.sceneflow.repository.FilmProjectRepository;
import com.sceneflow.repository.UserRepository;
import com.sceneflow.service.CrewMemberService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class CrewMemberServiceIT {

    @Autowired
    private CrewMemberService crewMemberService;

    @Autowired
    private CrewMemberRepository crewMemberRepository;

    @Autowired
    private FilmProjectRepository filmProjectRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long projectId;
    private String directorEmail;
    private String otherDirectorEmail;

    private CrewMemberRequest request;

    @BeforeEach
    void setUp() {

        directorEmail = UUID.randomUUID() + "@example.com";
        otherDirectorEmail = UUID.randomUUID() + "@example.com";

        User director = User.builder()
                .fullName("Test Yönetmeni")
                .email(directorEmail)
                .password(passwordEncoder.encode("Test1234"))
                .role(Role.DIRECTOR)
                .active(true)
                .build();

        director = userRepository.saveAndFlush(director);

        User otherDirector = User.builder()
                .fullName("Diğer Yönetmen")
                .email(otherDirectorEmail)
                .password(passwordEncoder.encode("Test1234"))
                .role(Role.DIRECTOR)
                .active(true)
                .build();

        userRepository.saveAndFlush(otherDirector);

        FilmProject project = FilmProject.builder()
                .title("Prodüksiyon Ekibi Test Filmi")
                .genre("Dram")
                .filmType("Uzun Metraj")
                .description("Prodüksiyon ekibi integration test projesi")
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(30))
                .totalBudget(new BigDecimal("100000"))
                .status(ProjectStatus.PRE_PRODUCTION)
                .director(director)
                .build();

        projectId = filmProjectRepository
                .saveAndFlush(project).getId();

        request = new CrewMemberRequest();

        request.setFullName("Ahmet Demir");
        request.setDepartment(CrewDepartment.CAMERA);
        request.setPosition("Görüntü Yönetmeni");
        request.setEmail("ahmet@example.com");
        request.setPhone("05550000000");
        request.setDailyRate(new BigDecimal("8500"));
        request.setStatus(CrewStatus.CONFIRMED);
        request.setNotes("Ana kamera sorumlusu.");
    }

    // TEST 1 - Ekip üyesinin veritabanına kaydedilmesi

    @Test
    void ekipUyesiVeritabaninaKaydedilmeli() {

        CrewMember saved = crewMemberService.createCrewMember(
                projectId, request, directorEmail);

        crewMemberRepository.flush();

        assertNotNull(saved.getId());

        CrewMember databaseMember = crewMemberRepository
                .findById(saved.getId())
                .orElseThrow();

        assertEquals("Ahmet Demir",
                databaseMember.getFullName());

        assertEquals(CrewDepartment.CAMERA,
                databaseMember.getDepartment());

        assertEquals("Görüntü Yönetmeni",
                databaseMember.getPosition());

        assertEquals(0, new BigDecimal("8500")
                .compareTo(databaseMember.getDailyRate()));

        assertEquals(CrewStatus.CONFIRMED,
                databaseMember.getStatus());

        assertEquals(projectId,
                databaseMember.getFilmProject().getId());

        assertNotNull(databaseMember.getCreatedAt());
    }

    // TEST 2 - Ekip üyelerinin listelenmesi

    @Test
    void projeyeAitEkipUyeleriListelenmeli() {

        crewMemberService.createCrewMember(
                projectId, request, directorEmail);

        request.setFullName("Zeynep Kaya");
        request.setDepartment(CrewDepartment.SOUND);
        request.setPosition("Ses Teknisyeni");
        request.setEmail("zeynep@example.com");
        request.setDailyRate(new BigDecimal("5000"));

        crewMemberService.createCrewMember(
                projectId, request, directorEmail);

        crewMemberRepository.flush();

        List<CrewMember> members =
                crewMemberService.getCrewMembers(
                        projectId, directorEmail);

        assertEquals(2, members.size());

        assertEquals("Ahmet Demir",
                members.get(0).getFullName());

        assertEquals("Zeynep Kaya",
                members.get(1).getFullName());
    }

    // TEST 3 - Ekip üyesinin güncellenmesi

    @Test
    void ekipUyesiVeritabanindaGuncellenmeli() {

        CrewMember saved = crewMemberService.createCrewMember(
                projectId, request, directorEmail);

        request.setDepartment(CrewDepartment.DIRECTION);
        request.setPosition("Yönetmen Yardımcısı");
        request.setDailyRate(new BigDecimal("10000"));
        request.setStatus(CrewStatus.PLANNED);

        crewMemberService.updateCrewMember(
                projectId,
                saved.getId(),
                request,
                directorEmail);

        crewMemberRepository.flush();

        CrewMember updated = crewMemberRepository
                .findById(saved.getId())
                .orElseThrow();

        assertEquals(CrewDepartment.DIRECTION,
                updated.getDepartment());

        assertEquals("Yönetmen Yardımcısı",
                updated.getPosition());

        assertEquals(0, new BigDecimal("10000")
                .compareTo(updated.getDailyRate()));

        assertEquals(CrewStatus.PLANNED,
                updated.getStatus());
    }

    // TEST 4 - Ekip üyesinin silinmesi

    @Test
    void ekipUyesiVeritabanindanSilinebilmeli() {

        CrewMember saved = crewMemberService.createCrewMember(
                projectId, request, directorEmail);

        Long crewMemberId = saved.getId();

        crewMemberService.deleteCrewMember(
                projectId,
                crewMemberId,
                directorEmail);

        crewMemberRepository.flush();

        assertFalse(crewMemberRepository
                .existsById(crewMemberId));

        assertEquals(0, crewMemberRepository
                .countByFilmProjectId(projectId));
    }

    // TEST 5 - Negatif ücretin kaydedilmemesi

    @Test
    void negatifGunlukUcretVeritabaninaKaydedilmemeli() {

        request.setDailyRate(new BigDecimal("-500"));

        assertThrows(IllegalArgumentException.class, () ->
                crewMemberService.createCrewMember(
                        projectId, request, directorEmail));

        assertEquals(0, crewMemberRepository
                .countByFilmProjectId(projectId));
    }

    // TEST 6 - Yetkisiz kullanıcının erişiminin engellenmesi

    @Test
    void baskaYonetmenEkipUyesineErisememeli() {

        CrewMember saved = crewMemberService.createCrewMember(
                projectId, request, directorEmail);

        assertThrows(IllegalArgumentException.class, () ->
                crewMemberService.getCrewMemberById(
                        projectId,
                        saved.getId(),
                        otherDirectorEmail));

        assertThrows(IllegalArgumentException.class, () ->
                crewMemberService.updateCrewMember(
                        projectId,
                        saved.getId(),
                        request,
                        otherDirectorEmail));

        assertThrows(IllegalArgumentException.class, () ->
                crewMemberService.deleteCrewMember(
                        projectId,
                        saved.getId(),
                        otherDirectorEmail));

        assertTrue(crewMemberRepository
                .existsById(saved.getId()));
    }
}