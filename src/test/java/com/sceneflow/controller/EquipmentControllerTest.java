package com.sceneflow.controller;

import com.sceneflow.entity.*;
import com.sceneflow.enums.*;
import com.sceneflow.repository.EquipmentRepository;
import com.sceneflow.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;
import java.security.Principal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EquipmentControllerTest {
    private final FilmProjectService projects = mock(FilmProjectService.class);
    private final EquipmentRepository items = mock(EquipmentRepository.class);
    private final ExpenseService expenses = mock(ExpenseService.class);
    private final EquipmentController controller = new EquipmentController(projects, items, expenses);
    private final Principal user = () -> "director@example.org";
    private final FilmProject film = FilmProject.builder().id(7L).build();
    private final RedirectAttributesModelMap flash = new RedirectAttributesModelMap();

    EquipmentControllerTest() {
        when(projects.getProjectById(7L, user.getName())).thenReturn(film);
    }

    @Test void listIncludesOnlyActiveEquipmentCosts() {
        var cost = Expense.builder().category(ExpenseCategory.EQUIPMENT).status(ExpenseStatus.PAID).build();
        when(expenses.getExpenses(7L, user.getName())).thenReturn(List.of(cost,
                cost.toBuilder().status(ExpenseStatus.CANCELLED).build(),
                cost.toBuilder().category(ExpenseCategory.CAST).build()));
        var model = new ExtendedModelMap();
        assertEquals("director/equipment/list", controller.list(7L, user, model));
        assertEquals(List.of(cost), model.get("costs"));
        assertSame(film, model.get("project"));
        verify(items).findByFilmProjectIdOrderByIdDesc(7L);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 9999})
    void quantityLimitsAccepted(int count) {
        assertEquals("redirect:/director/projects/7/equipment",
                controller.save(7L, user, null, " Kamera ", count, "Hazır", flash));
        verify(items).save(argThat(e -> e.getFilmProject() == film && e.getQuantity() == count
                && e.getName().equals("Kamera") && e.getStatus().equals("Hazır")));
    }

    @ParameterizedTest
    @CsvSource({"0, Hazır, 5", "10000, Hazır, 5", "1, Yanlış, 5", "1, Hazır, 121", "1, Hazır, 0"})
    void invalidInputNeverSaved(int count, String status, int length) {
        controller.save(7L, user, null, "A".repeat(length), count, status, flash);
        assertTrue(flash.getFlashAttributes().containsKey("error"));
        verifyNoInteractions(items);
    }

    @Test void updateExistingItem() {
        var item = new Equipment();
        when(items.findByIdAndFilmProjectId(3L, 7L)).thenReturn(Optional.of(item));
        controller.save(7L, user, 3L, "Işık", 2, "Kullanımda", flash);
        verify(items).save(item);
        assertEquals(2, item.getQuantity());
        assertEquals("Kullanımda", item.getStatus());
    }

    @Test void foreignItemCannotBeUpdatedOrDeleted() {
        when(items.findByIdAndFilmProjectId(4L, 7L)).thenReturn(Optional.empty());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.save(7L, user, 4L, "Işık", 2, "Hazır", flash)).getStatusCode().value());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.delete(7L, 4L, user, flash)).getStatusCode().value());
        verify(items, never()).save(any());
        verify(items, never()).delete(any());
    }

    @Test void foreignProjectCannotListItems() {
        when(projects.getProjectById(8L, user.getName())).thenThrow(new IllegalArgumentException());
        assertEquals(404, assertThrows(ResponseStatusException.class,
                () -> controller.list(8L, user, new ExtendedModelMap())).getStatusCode().value());
        verifyNoInteractions(items, expenses);
    }

    @Test void deletePreservesBudget() {
        var item = new Equipment();
        when(items.findByIdAndFilmProjectId(3L, 7L)).thenReturn(Optional.of(item));
        assertEquals("redirect:/director/projects/7/equipment", controller.delete(7L, 3L, user, flash));
        verify(items).delete(item);
        verifyNoInteractions(expenses);
    }
}
