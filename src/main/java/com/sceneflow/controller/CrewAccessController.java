package com.sceneflow.controller;

import com.sceneflow.service.impl.CrewAccessService;
import lombok.RequiredArgsConstructor;
import java.security.Principal;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequiredArgsConstructor
@RequestMapping("/director/projects/{pid}/{kind:cast|crew}/{mid}/access")
public class CrewAccessController {
    private final CrewAccessService access;

    @GetMapping
    public String page(@PathVariable Long pid,@PathVariable String kind,@PathVariable Long mid,
                       Principal principal,Model model) {
        try {
            model.addAttribute("setup",access.setup(pid,kind,mid,principal.getName()));
        } catch(IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        model.addAttribute("projectId",pid);
        model.addAttribute("memberPath","/director/projects/"+pid+"/"+kind+"/"+mid);
        return "director/access";
    }

    @PostMapping
    public String save(@PathVariable Long pid,@PathVariable String kind,@PathVariable Long mid,
                       @RequestParam Long accountId,@RequestParam(required=false) Set<Long> sceneIds,
                       Principal principal,RedirectAttributes flash) {
        try {
            access.assign(pid,kind,mid,principal.getName(),accountId,sceneIds==null?Set.of():sceneIds);
            flash.addFlashAttribute("success","Hesap bağlantısı ve sahneler kaydedildi.");
        } catch(IllegalArgumentException ex) {
            flash.addFlashAttribute("error",ex.getMessage());
        }
        return "redirect:/director/projects/"+pid+"/"+kind+"/"+mid+"/access";
    }

    @PostMapping("/revoke")
    public String revoke(@PathVariable Long pid,@PathVariable String kind,@PathVariable Long mid,
                         Principal principal,RedirectAttributes flash) {
        try {
            access.revoke(pid,kind,mid,principal.getName());
        } catch(IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        flash.addFlashAttribute("success","Bu görev için hesap erişimi kaldırıldı.");
        return "redirect:/director/projects/"+pid+"/"+kind+"/"+mid+"/access";
    }
}
