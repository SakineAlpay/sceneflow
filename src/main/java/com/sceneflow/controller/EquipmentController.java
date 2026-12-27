package com.sceneflow.controller;

import com.sceneflow.entity.*;
import com.sceneflow.enums.*;
import com.sceneflow.repository.EquipmentRepository;
import com.sceneflow.service.*;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/director/projects/{projectId}/equipment")
public class EquipmentController {
    private final FilmProjectService projects;
    private final EquipmentRepository equipment;
    private final ExpenseService expenses;
    private static final List<String> STATES = List.of("Planlandı","Hazır","Kullanımda","İade edildi");

    private FilmProject project(Long id, Principal principal) {
        try {
            return projects.getProjectById(id,principal.getName());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    private Equipment item(Long pid,Long id) {
        return equipment.findByIdAndFilmProjectId(id,pid)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @GetMapping
    public String list(@PathVariable("projectId") Long pid, Principal principal, Model model) {
        model.addAttribute("project",project(pid,principal));
        model.addAttribute("projectId",pid);
        model.addAttribute("items",equipment.findByFilmProjectIdOrderByIdDesc(pid));
        model.addAttribute("states",STATES);
        model.addAttribute("costs",expenses.getExpenses(pid,principal.getName()).stream()
                .filter(e -> e.getCategory()==ExpenseCategory.EQUIPMENT && e.getStatus()!=ExpenseStatus.CANCELLED)
                .toList());
        return "director/equipment/list";
    }

    @PostMapping
    public String save(@PathVariable("projectId") Long pid, Principal principal,
                       @RequestParam(value="id",required=false) Long id,
                       @RequestParam("name") String name, @RequestParam("quantity") int quantity,
                       @RequestParam("status") String status, RedirectAttributes flash) {
        FilmProject film=project(pid,principal);
        if(name.isBlank() || name.length()>120 || quantity<1 || quantity>9999 || !STATES.contains(status)) {
            flash.addFlashAttribute("error","Kaynak adını, durumunu ve adedi (1–9999) kontrol edin.");
        } else {
            Equipment entry=id==null ? new Equipment() : item(pid,id);
            entry.setFilmProject(film);
            entry.setName(name.strip());
            entry.setQuantity(quantity);
            entry.setStatus(status);
            equipment.save(entry);
            flash.addFlashAttribute("success","Kaynak kaydedildi.");
        }
        return "redirect:/director/projects/"+pid+"/equipment";
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable("projectId") Long pid,@PathVariable("id") Long id,
                         Principal principal,RedirectAttributes flash) {
        project(pid,principal);
        equipment.delete(item(pid,id));
        flash.addFlashAttribute("success","Kaynak silindi. Bütçe kayıtları korundu.");
        return "redirect:/director/projects/"+pid+"/equipment";
    }
}
