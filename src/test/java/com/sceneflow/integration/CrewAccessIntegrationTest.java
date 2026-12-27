package com.sceneflow.integration;

import com.sceneflow.TestcontainersConfiguration;
import com.sceneflow.entity.*;
import com.sceneflow.enums.*;
import com.sceneflow.service.impl.CrewAccessService;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class CrewAccessIntegrationTest {
    @Autowired EntityManager em;
    @Autowired CrewAccessService service;
    User director,actor,other;
    FilmProject film;
    CastMember member;
    Scene scene;
    ShootingSchedule shoot;
    User user(Role role) {
        User u=User.builder().fullName("Test").email(UUID.randomUUID()+"@example.com")
                .role(role).active(true).password("unused").build();
        em.persist(u);
        return u;
    }
    @BeforeEach void setup(){
        director=user(Role.DIRECTOR);
        actor=user(Role.CREW_MEMBER);
        other=user(Role.CREW_MEMBER);
        film=FilmProject.builder().director(director).title("Deniz").genre("Dram").filmType("Dizi")
                .description("Test filmi").totalBudget(BigDecimal.TEN).startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(10)).build();
        em.persist(film);
        member=CastMember.builder().fullName("Ela").email(actor.getEmail()).characterName("Ada")
                .filmProject(film).dailyRate(BigDecimal.TEN).build();
        em.persist(member);
        scene=Scene.builder().filmProject(film).sceneNumber(1).title("Sabah").location("Ev")
                .description("Test").estimatedDuration(5).timeOfDay(TimeOfDay.DAY).sceneType(SceneType.INTERIOR).build();
        em.persist(scene);
        shoot=ShootingSchedule.builder().scene(scene).startAt(LocalDate.now().atTime(9,0))
                .endAt(LocalDate.now().atTime(11,0)).build();
        em.persist(shoot);
        em.flush();
    }
    void assign(){
        service.assign(film.getId(),"cast",member.getId(),director.getEmail(),actor.getId(),Set.of(scene.getId()));
    }
    @Test void assignmentRefreshAndRevocation(){
        assertTrue(service.tasks(actor).isEmpty());
        assign();
        em.flush();em.clear();
        assertTrue(service.tasks(other).isEmpty());
        var task=service.tasks(actor).get(0);
        assertEquals("Deniz",task.film());
        assertEquals(0,task.rate().compareTo(BigDecimal.TEN));
        assertEquals(1,task.calls().size());
        em.find(ShootingSchedule.class,shoot.getId()).setStatus(ShootingStatus.POSTPONED);
        assertEquals("Ertelendi",service.tasks(actor).get(0).calls().get(0).status());
        service.revoke(film.getId(),"cast",member.getId(),director.getEmail());
        assertTrue(service.tasks(actor).isEmpty());
        assertNotNull(em.find(CastMember.class,member.getId()));
    }
    @Test void rejectsOtherDirector(){
        User stranger=user(Role.DIRECTOR);
        assertThrows(IllegalArgumentException.class,()->service.setup(film.getId(),"cast",member.getId(),stranger.getEmail()));
    }
    @Test void rejectsDifferentAccount(){
        assertThrows(IllegalArgumentException.class,()->service.assign(film.getId(),"cast",member.getId(),
                director.getEmail(),other.getId(),Set.of()));
    }
    @Test void rejectsUnknownScene(){
        assertThrows(IllegalArgumentException.class,()->service.assign(film.getId(),"cast",member.getId(),
                director.getEmail(),actor.getId(),Set.of(-1L)));
    }
    @Test void crewSeesNoUnassignedCalls(){
        var tech=CrewMember.builder().filmProject(film).email(other.getEmail()).department(CrewDepartment.CAMERA)
                .position("Kamera").fullName("Ece").dailyRate(BigDecimal.ONE).build();
        em.persist(tech);
        service.assign(film.getId(),"crew",tech.getId(),director.getEmail(),other.getId(),Set.of());
        assertTrue(service.tasks(other).get(0).calls().isEmpty());
        tech.setStatus(CrewStatus.CANCELLED);
        assertTrue(service.tasks(other).isEmpty());
    }
    @Test void memberDeletionRemovesAccess(){
        assign();em.flush();em.remove(member);em.flush();em.clear();
        assertTrue(service.tasks(actor).isEmpty());
    }

    @Autowired org.springframework.web.context.WebApplicationContext context;
    @Test void rendersPagesAndEnforcesRoles() throws Exception {
        film.setPosterData(new byte[]{1,2,3});
        shoot.setStartAt(LocalDate.now().plusDays(2).atTime(18,0));
        shoot.setEndAt(LocalDate.now().plusDays(2).atTime(20,0));
        em.flush();
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
                .apply(org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity()).build();
        var boss=org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                .user(director.getEmail()).roles("DIRECTOR");
        var worker=org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                .user(actor.getEmail()).roles("CREW_MEMBER");
        String path="/director/projects/"+film.getId()+"/cast/"+member.getId()+"/access";
        var page=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path).with(boss))
                .andReturn().getResponse();
        assertEquals(200,page.getStatus());
        assertTrue(page.getContentAsString().contains("saveAccess"));
        var blocked=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(path).with(worker))
                .andReturn().getResponse();
        assertEquals(403,blocked.getStatus());
        var saved=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(path)
                .with(boss).with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                .param("sceneIds",scene.getId().toString()).param("accountId",actor.getId().toString()))
                .andReturn().getResponse();
        assertEquals(302,saved.getStatus());
        var home=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/crew/dashboard").with(worker))
                .andReturn().getResponse();
        assertEquals(200,home.getStatus());
        assertTrue(home.getContentAsString().contains("Sabah"));
        assertTrue(home.getContentAsString().contains("data:image/jpeg;base64,AQID"));
        assertTrue(home.getContentAsString().contains("18:00"));
        assertFalse(home.getContentAsString().contains(director.getEmail()));
    }

    @Test void crewNavigationUsesSeparatePrivatePages() throws Exception {
        assign();
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
                .apply(org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity()).build();
        for(String page:List.of("dashboard","scenes","schedule","account")){
            String url="/crew/"+page;
            for(User viewer:List.of(actor,other,director)){
                var login=org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                        .user(viewer.getEmail()).roles(viewer.getRole().name());
                var response=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .get(url).with(login)).andReturn().getResponse();
                if(viewer==director){ assertEquals(403,response.getStatus()); continue; }
                assertEquals(200,response.getStatus());
                String html=response.getContentAsString();
                for(String tab:List.of("dashboard","scenes","schedule","account"))
                    assertTrue(html.contains("href=\"/crew/"+tab+"\""),tab);
                assertTrue(html.contains("aria-current=\"page\""));
                assertEquals(viewer==actor,html.contains("Deniz"));
                assertEquals(viewer==actor && !page.equals("account"),html.contains("Sabah"));
                assertEquals(viewer==actor && page.equals("account"),html.contains(actor.getEmail()));
                if(page.equals("dashboard") && viewer==actor){
                    assertTrue(html.contains("/crew/schedule#job-0"));
                    assertTrue(html.contains("/crew/account#job-0"));
                }
            }
        }
    }

    @Autowired org.springframework.security.crypto.password.PasswordEncoder encoder;

    @Test void profileOnlyChangesLoggedInMember() throws Exception {
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
                .apply(org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity()).build();
        var login=org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                .user(actor.getEmail()).roles("CREW_MEMBER");
        var response=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .post("/crew/account/name").with(login)
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                .param("email",other.getEmail()).param("role","DIRECTOR").param("fullName","  Baran Kaya  "))
                .andReturn().getResponse();
        assertEquals("/crew/account",response.getRedirectedUrl());
        em.flush(); em.clear();
        var saved=em.find(User.class,actor.getId());
        assertEquals("Baran Kaya",saved.getFullName());
        assertEquals(actor.getEmail(),saved.getEmail());
        assertEquals(Role.CREW_MEMBER,saved.getRole());
        assertEquals("Test",em.find(User.class,other.getId()).getFullName());
        var page=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .get("/crew/account").with(login)).andReturn().getResponse().getContentAsString();
        assertTrue(page.contains("/crew/account/name"));
        assertTrue(page.contains("/crew/account/password"));
        assertTrue(page.contains("Baran Kaya"));
        assertEquals(403,mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .post("/crew/account/name").with(login).param("fullName","Hatalı"))
                .andReturn().getResponse().getStatus());
    }

    @Test void passwordRequiresCurrentAndMatchingConfirmation() throws Exception {
        var mvc=org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup(context)
                .apply(org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity()).build();
        actor.setPassword(encoder.encode("Before123"));
        String original=actor.getPassword();
        for(int i=0;i<3;i++){
            var result=mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                    .post("/crew/account/password")
                    .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
                            .user(actor.getEmail()).roles("CREW_MEMBER"))
                    .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                    .param("currentPassword",i==0?"Wrong123":"Before123")
                    .param("newPassword","After1234")
                    .param("repeatPassword",i==1?"Mismatch":"After1234")).andReturn();
            if(i<2){
                assertEquals(original,actor.getPassword());
                assertTrue(result.getFlashMap().containsKey("passwordError"));
            } else {
                assertEquals("/login?passwordChanged",result.getResponse().getRedirectedUrl());
                assertTrue(encoder.matches("After1234",actor.getPassword()));
                assertFalse(encoder.matches("Before123",actor.getPassword()));
            }
        }
    }
}
