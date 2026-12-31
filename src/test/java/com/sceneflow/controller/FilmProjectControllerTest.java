package com.sceneflow.controller;

import com.sceneflow.dto.FilmProjectRequest;
import com.sceneflow.entity.FilmProject;
import com.sceneflow.service.FilmProjectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import java.security.Principal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FilmProjectControllerTest {
    private final FilmProjectService service = mock(FilmProjectService.class);
    private final FilmProjectController controller = new FilmProjectController(service);
    private final Principal user = () -> "director@example.org";
    private final FilmProject project = FilmProject.builder().id(7L).title("Fener").build();
    private final ExtendedModelMap model = new ExtendedModelMap();
    private final RedirectAttributesModelMap flash = new RedirectAttributesModelMap();
    private final FilmProjectRequest form = new FilmProjectRequest();
    private final BeanPropertyBindingResult errors = new BeanPropertyBindingResult(form, "projectRequest");

    @ParameterizedTest
    @ValueSource(strings = {"scenes", "cast", "schedule", "budget"})
    void singleProjectOpensRequestedModule(String module) {
        when(service.getProjects(user.getName())).thenReturn(List.of(project));
        assertEquals("redirect:/director/projects/7/" + module, controller.listProjects(module, model, user));
    }

    @Test void multipleProjectsRequireSelection() {
        when(service.getProjects(user.getName())).thenReturn(List.of(project, new FilmProject()));
        assertEquals("director/projects/list", controller.listProjects("budget", model, user));
        assertEquals("Bütçe Yönetimi", model.get("selectedModuleLabel"));
        assertEquals("budget", model.get("selectedModule"));
    }

    @Test void invalidModuleNeverRedirects() {
        when(service.getProjects(user.getName())).thenReturn(List.of(project));
        assertEquals("director/projects/list", controller.listProjects("unknown", model, user));
        assertNull(model.get("selectedModule"));
        assertEquals(List.of(project), model.get("projects"));
    }

    @Test void newProjectFormAndSave() {
        assertEquals("director/projects/create", controller.createProjectPage(model));
        assertInstanceOf(FilmProjectRequest.class, model.get("projectRequest"));
        assertEquals("redirect:/director/projects", controller.createProject(form, errors, user, model, flash));
        verify(service).createProject(form, user.getName());
        assertTrue(flash.getFlashAttributes().containsKey("success"));
    }

    @Test void invalidInputsNeverReachService() {
        errors.reject("invalid");
        assertEquals("director/projects/create", controller.createProject(form, errors, user, model, flash));
        assertEquals("director/projects/edit", controller.updateProject(7L, form, errors, user, model, flash));
        assertEquals(7L, model.get("projectId"));
        verifyNoInteractions(service);
    }

    @Test void duplicateTitleReturnsToForm() {
        when(service.createProject(form, user.getName())).thenThrow(new IllegalArgumentException("duplicate"));
        assertEquals("director/projects/create", controller.createProject(form, errors, user, model, flash));
        assertEquals("duplicate", model.get("error"));
        assertTrue(flash.getFlashAttributes().isEmpty());
    }

    @Test void posterIsNotCached() {
        project.setPosterData(new byte[]{1,2,3});
        when(service.getProjectById(7L, user.getName())).thenReturn(project);
        var response = controller.poster(7L, user);
        assertEquals(200, response.getStatusCode().value());
        assertEquals("no-store", response.getHeaders().getCacheControl());
        assertArrayEquals(project.getPosterData(), response.getBody());
    }

    @Test void missingPosterAndMissingProjectReturnSameStatus() {
        when(service.getProjectById(7L, user.getName())).thenReturn(project);
        assertEquals(404, controller.poster(7L, user).getStatusCode().value());
        when(service.getProjectById(8L, user.getName())).thenThrow(new IllegalArgumentException());
        assertEquals(404, controller.poster(8L, user).getStatusCode().value());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.projectDetails(8L, user, model)).getStatusCode().value());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.editProjectPage(8L, user, model)).getStatusCode().value());
    }

    @Test void detailsAndEditLoadOwnedProject() {
        when(service.getProjectById(7L, user.getName())).thenReturn(project);
        assertEquals("director/projects/detail", controller.projectDetails(7L, user, model));
        assertSame(project, model.get("project"));
        assertEquals("director/projects/edit", controller.editProjectPage(7L, user, model));
        assertEquals("Fener", ((FilmProjectRequest) model.get("projectRequest")).getTitle());
        assertEquals(7L, model.get("projectId"));
    }

    @Test void successfulUpdateRedirectsToDetails() {
        assertEquals("redirect:/director/projects/7", controller.updateProject(7L, form, errors, user, model, flash));
        verify(service).updateProject(7L, form, user.getName());
        assertTrue(flash.getFlashAttributes().containsKey("success"));
    }

    @Test void updateFailurePreservesError() {
        when(service.updateProject(7L, form, user.getName())).thenThrow(new IllegalArgumentException("invalid"));
        assertEquals("director/projects/edit", controller.updateProject(7L, form, errors, user, model, flash));
        assertEquals("invalid", model.get("error"));
    }

    @Test void deletionReturnsToList() {
        assertEquals("redirect:/director/projects", controller.deleteProject(7L, user, flash));
        verify(service).deleteProject(7L, user.getName());
        assertTrue(flash.getFlashAttributes().containsKey("success"));
    }

    @Test void deletionFailureShowsError() {
        doThrow(new IllegalArgumentException("missing")).when(service).deleteProject(7L, user.getName());
        assertEquals("redirect:/director/projects", controller.deleteProject(7L, user, flash));
        assertEquals("missing", flash.getFlashAttributes().get("error"));
    }
}
