package com.sceneflow.service;

import com.sceneflow.dto.FilmProjectRequest;
import com.sceneflow.entity.User;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.enums.Role;
import com.sceneflow.enums.ProjectStatus;
import com.sceneflow.repository.FilmProjectRepository;
import com.sceneflow.service.impl.FilmProjectServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FilmProjectServiceTest {
    private final FilmProjectRepository repo = mock(FilmProjectRepository.class);
    private final UserService users = mock(UserService.class);
    private final FilmProjectServiceImpl service = new FilmProjectServiceImpl(repo, users);
    private final String email = "film@example.org";
    private final User director = User.builder().id(7L).role(Role.DIRECTOR).active(true).build();

    FilmProjectServiceTest() {
        when(users.findByEmail(email)).thenReturn(director);
    }

    private FilmProjectRequest form() {
        var r = new FilmProjectRequest();
        r.setTitle("  Fener  ");
        r.setGenre("Dram");
        r.setFilmType("Kısa Film");
        r.setDescription("Bir fenerin hikâyesi");
        r.setTotalBudget(BigDecimal.ZERO);
        r.setStartDate(LocalDate.now().plusDays(2));
        r.setEndDate(r.getStartDate());
        return r;
    }

    @Test void sameDayAndZeroBudgetAreAllowed() {
        when(repo.save(any(FilmProject.class))).thenAnswer(call -> call.getArgument(0));
        var result = service.createProject(form(), email);
        assertEquals("Fener", result.getTitle());
        assertSame(director, result.getDirector());
        assertEquals(ProjectStatus.PRE_PRODUCTION, result.getStatus());
        assertEquals(BigDecimal.ZERO, result.getTotalBudget());
    }

    @Test void duplicateTitleRejectedForSameDirector() {
        when(repo.existsByTitleIgnoreCaseAndDirectorId("Fener", 7L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.createProject(form(), email));
        verify(repo, never()).save(any());
    }

    @Test void cannotDeleteAnotherDirectorsProject() {
        when(repo.findByIdAndDirectorId(9L, 7L)).thenReturn(Optional.empty());
        assertThrows(IllegalArgumentException.class, () -> service.deleteProject(9L, email));
        verify(repo).findByIdAndDirectorId(9L, 7L);
        verify(repo, never()).delete(any());
    }

    @Test void inactiveDirectorDenied() {
        director.setActive(false);
        assertThrows(AccessDeniedException.class, () -> service.getProjects(email));
        verifyNoInteractions(repo);
    }

    @Test void crewCannotCreateProject() {
        director.setRole(Role.CREW_MEMBER);
        assertThrows(AccessDeniedException.class, () -> service.createProject(form(), email));
        verifyNoInteractions(repo);
    }

    @Test void negativeBudgetRejected() {
        var r = form();
        r.setTotalBudget(new BigDecimal("-0.01"));
        assertThrows(IllegalArgumentException.class, () -> service.createProject(r, email));
        verifyNoInteractions(repo);
    }

    @Test void reversedDatesRejected() {
        var r = form();
        r.setEndDate(r.getStartDate().minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> service.createProject(r, email));
        verifyNoInteractions(repo);
    }

    private FilmProject existing() {
        var film = FilmProject.builder().id(9L).director(director).title("Eski")
                .posterData(new byte[]{7}).build();
        when(repo.findByIdAndDirectorId(9L, 7L)).thenReturn(Optional.of(film));
        return film;
    }

    @Test void updateTrimsTitleAndPreservesPoster() {
        var film = existing();
        var r = form();
        when(repo.save(film)).thenReturn(film);
        assertSame(film, service.updateProject(9L, r, email));
        assertEquals("Fener", film.getTitle());
        assertEquals(r.getTotalBudget(), film.getTotalBudget());
        assertEquals(r.getEndDate(), film.getEndDate());
        assertArrayEquals(new byte[]{7}, film.getPosterData());
        verify(repo).existsByTitleIgnoreCaseAndDirectorId("Fener", 7L);
    }

    @Test void duplicateRenameDoesNotChangeProject() {
        var film = existing();
        when(repo.existsByTitleIgnoreCaseAndDirectorId("Fener", 7L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class, () -> service.updateProject(9L, form(), email));
        assertEquals("Eski", film.getTitle());
        verify(repo, never()).save(any());
    }

    @Test void deleteOwnedProject() {
        var film = existing();
        service.deleteProject(9L, email);
        verify(repo).delete(film);
    }

    @Test void listOnlyDirectorProjects() {
        var films = java.util.List.of(FilmProject.builder().director(director).build());
        when(repo.findByDirectorIdOrderByCreatedAtDesc(7L)).thenReturn(films);
        assertEquals(films, service.getProjects(email));
    }

    @Test void rejectPastStartDate() {
        var r = form();
        r.setStartDate(LocalDate.now().minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> service.createProject(r, email));
        verifyNoInteractions(repo);
    }

    @Test void rejectMissingEndDate() {
        var r = form();
        r.setEndDate(null);
        assertThrows(IllegalArgumentException.class, () -> service.createProject(r, email));
        verifyNoInteractions(repo);
    }

    @Test void rejectSingleLetterTitleAfterTrim() {
        var r = form();
        r.setTitle(" A ");
        assertThrows(IllegalArgumentException.class, () -> service.createProject(r, email));
        verifyNoInteractions(repo);
    }
}
