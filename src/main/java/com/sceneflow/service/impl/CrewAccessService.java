package com.sceneflow.service.impl;

import com.sceneflow.entity.*;
import com.sceneflow.enums.*;
import com.sceneflow.repository.*;
import com.sceneflow.service.FilmProjectService;
import jakarta.persistence.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly=true)
public class CrewAccessService {
    private final FilmProjectService projects;
    private final UserRepository users;
    private final CrewAccessRepository links;
    private final SceneRepository scenes;
    private final ShootingScheduleRepository shoots;
    private final EntityManager em;

    public record Setup(String film,String person,String email,String accountName,Long accountId,
                        boolean linked,List<Scene> options,Set<Long> selected) {}
    private static final Locale TR=Locale.forLanguageTag("tr-TR");
    private static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("d MMMM yyyy, EEEE",TR);
    private static final DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("HH:mm");
    public record Call(LocalDateTime start,LocalDateTime end,String scene,String location,
                       String status,ShootingStatus state,Long sceneId) {
        public String date(){return DATE.format(start);}
        public String time(){
            return CLOCK.format(start)+" – "+(start.toLocalDate().equals(end.toLocalDate())
                    ? CLOCK.format(end) : TIME.format(end));
        }
        public boolean upcoming(LocalDateTime now){
            return (state==ShootingStatus.PLANNED || state==ShootingStatus.IN_PROGRESS) && end.isAfter(now);
        }
    }
    public record Part(Integer number,String title,String location,String status,String timing,
                       String description, Integer minutes, String setting, String light) {}
    public record Task(String film,String job,BigDecimal rate,List<Part> scenes,List<Call> calls,
                       String poster, Call next) {
        public long getFinished() {
            return scenes.stream().filter(s -> "Tamamlandı".equals(s.status())).count();
        }
        public long getWorkDays() {
            Set<java.time.LocalDate> dates = new HashSet<>();
            for (var call : calls) {
                if (call.state() == ShootingStatus.CANCELLED || call.state() == ShootingStatus.POSTPONED) continue;
                var last = call.end().minusNanos(1).toLocalDate();
                for (var day = call.start().toLocalDate(); !day.isAfter(last); day = day.plusDays(1))
                    dates.add(day);
            }
            return dates.size();
        }
        public BigDecimal getEstimate() {
            return rate.multiply(BigDecimal.valueOf(getWorkDays()));
        }
    }
    private static String sceneLabel(SceneStatus status) {
        return switch(status) {
            case PLANNED -> "Planlandı";
            case READY -> "Hazır";
            case IN_PROGRESS -> "Çekiliyor";
            case COMPLETED -> "Tamamlandı";
            case POSTPONED -> "Ertelendi";
            case CANCELLED -> "İptal edildi";
        };
    }
    private record Member(CastMember actor,CrewMember tech) {
        String name(){return actor!=null ? actor.getFullName() : tech.getFullName();}
        String email(){return actor!=null ? actor.getEmail() : tech.getEmail();}
        FilmProject film(){return actor!=null ? actor.getFilmProject() : tech.getFilmProject();}
        BigDecimal rate(){return actor!=null ? actor.getDailyRate() : tech.getDailyRate();}
        boolean cancelled(){return actor!=null ? actor.getStatus()==CastStatus.CANCELLED : tech.getStatus()==CrewStatus.CANCELLED;}
        String job(){return actor!=null ? "Oyuncu · "+actor.getCharacterName() : "Ekip · "+tech.getPosition();}
    }

    static boolean matches(User user,String email) {
        return user!=null && user.isActive() && user.getRole()==Role.CREW_MEMBER
                && email!=null && !email.isBlank() && email.strip().equalsIgnoreCase(user.getEmail());
    }
    private Member member(Long pid,String kind,Long id,String director,boolean lock) {
        projects.getProjectById(pid,director);
        var mode=lock ? LockModeType.PESSIMISTIC_WRITE : LockModeType.NONE;
        CastMember actor="cast".equals(kind) ? em.find(CastMember.class,id,mode) : null;
        CrewMember tech="crew".equals(kind) ? em.find(CrewMember.class,id,mode) : null;
        Member m=new Member(actor,tech);
        if ((actor==null && tech==null) || !pid.equals(m.film().getId()))
            throw new IllegalArgumentException("Kişi bu projede bulunamadı.");
        return m;
    }
    private List<CrewAccess> existing(Member m) {
        return m.actor()!=null ? links.findByCastMemberId(m.actor().getId()) : links.findByCrewMemberId(m.tech().getId());
    }
    private User candidate(Member m) {
        if(m.cancelled() || m.email()==null || m.email().isBlank()) return null;
        return users.findByEmail(m.email().strip().toLowerCase(Locale.ROOT))
                .filter(u -> matches(u,m.email())).orElse(null);
    }
    public Setup setup(Long pid,String kind,Long id,String email) {
        Member m=member(pid,kind,id,email,false);
        User user=candidate(m);
        var current=existing(m);
        Set<Long> selected=new HashSet<>();
        for(var link:current)
            if(user!=null && user.getId().equals(link.getAccount().getId()) && link.getScene()!=null)
                selected.add(link.getScene().getId());
        return new Setup(m.film().getTitle(),m.name(),m.email(),user==null?null:user.getFullName(),
                user==null?null:user.getId(),!current.isEmpty(),scenes.findByFilmProjectIdOrderBySceneNumberAsc(pid),selected);
    }
    @Transactional
    public void assign(Long pid,String kind,Long id,String director,Long accountId,Set<Long> selected) {
        Member m=member(pid,kind,id,director,true);
        User user=candidate(m);
        if(user==null || !user.getId().equals(accountId))
            throw new IllegalArgumentException("Ekip hesabı doğrulanamadı. Sayfayı yenileyin.");
        var options=scenes.findByFilmProjectIdOrderBySceneNumberAsc(pid).stream()
                .filter(s -> selected.contains(s.getId())).toList();
        if(options.size()!=selected.size()) throw new IllegalArgumentException("Sahne bu projeye ait değil.");
        links.deleteAll(existing(m));
        add(m,user,null);
        for(var scene:options) add(m,user,scene);
    }
    private void add(Member m,User user,Scene scene) {
        var row=new CrewAccess();
        row.setAccount(user);
        row.setCastMember(m.actor());
        row.setCrewMember(m.tech());
        row.setScene(scene);
        links.save(row);
    }
    @Transactional
    public void revoke(Long pid,String kind,Long id,String director) {
        links.deleteAll(existing(member(pid,kind,id,director,true)));
    }
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");
    private static String status(ShootingStatus status) {
        return switch(status) {
            case PLANNED -> "Planlandı";
            case IN_PROGRESS -> "Devam ediyor";
            case COMPLETED -> "Tamamlandı";
            case POSTPONED -> "Ertelendi";
            case CANCELLED -> "İptal edildi";
        };
    }
    public List<Task> tasks(User account) {
        if(!matches(account,account.getEmail())) return List.of();
        Map<Member,List<Scene>> assigned=new LinkedHashMap<>();
        var rows=links.findByAccountIdOrderByIdDesc(account.getId());
        for(var row:rows) {
            if(row.getScene()!=null) continue;
            var m=new Member(row.getCastMember(),row.getCrewMember());
            if(!m.cancelled() && matches(account,m.email())) assigned.put(m,new ArrayList<>());
        }
        for(var row:rows) {
            var m=new Member(row.getCastMember(),row.getCrewMember());
            var scene=row.getScene();
            if(scene!=null && assigned.containsKey(m) && scene.getFilmProject().getId().equals(m.film().getId()))
                assigned.get(m).add(scene);
        }
        List<Task> result=new ArrayList<>();
        var now=LocalDateTime.now();
        for(var entry:assigned.entrySet()) {
            var m=entry.getKey();
            var work=entry.getValue();
            work.sort(Comparator.comparing(Scene::getSceneNumber));
            Set<Long> ids=new HashSet<>();
            for(var scene:work) ids.add(scene.getId());
            var calls=ids.isEmpty()?List.<Call>of():shoots.findByScene_FilmProject_IdOrderByStartAtAsc(m.film().getId())
                    .stream().filter(s -> ids.contains(s.getScene().getId()))
                    .map(s -> new Call(s.getStartAt(),s.getEndAt(),s.getScene().getTitle(),
                            s.getScene().getLocation(),status(s.getStatus()),s.getStatus(),s.getScene().getId())).toList();
            var next=calls.stream().filter(c -> c.upcoming(now)).findFirst().orElse(null);
            var parts=work.stream().map(scene -> {
                var own=calls.stream().filter(c -> c.sceneId().equals(scene.getId())).toList();
                String timing=own.stream().filter(c -> c.upcoming(now)).findFirst()
                        .map(c -> TIME.format(c.start())).orElse(own.isEmpty()?"Takvim kaydı yok":"Yaklaşan çekim yok");
                return new Part(scene.getSceneNumber(),scene.getTitle(),scene.getLocation(),sceneLabel(scene.getStatus()),timing,
                        scene.getDescription(),scene.getEstimatedDuration(),
                        switch(scene.getSceneType()){
                            case INTERIOR -> "İç mekân";
                            case EXTERIOR -> "Dış mekân";
                            case BOTH -> "İç ve dış mekân";
                        },
                        switch(scene.getTimeOfDay()){
                            case DAY -> "Gündüz";
                            case NIGHT -> "Gece";
                            case DAWN -> "Şafak";
                            case DUSK -> "Gün batımı";
                        });
            }).toList();
            byte[] image=m.film().getPosterData();
            String poster=image==null || image.length==0 ? null :
                    "data:image/jpeg;base64,"+Base64.getEncoder().encodeToString(image);
            result.add(new Task(m.film().getTitle(),m.job(),m.rate(),parts,calls,poster,next));
        }
        result.sort(Comparator.comparing(task -> task.next()==null ? LocalDateTime.MAX : task.next().start()));
        return result;
    }
}
