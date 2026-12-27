package com.sceneflow.service.impl;

import com.sceneflow.entity.*;
import com.sceneflow.enums.*;
import com.sceneflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class BudgetEstimator {
    private final CastMemberRepository cast;
    private final CrewMemberRepository crew;
    private final ShootingScheduleRepository calendar;
    private final EquipmentRepository gear;
    private static final Pattern MEAL = Pattern.compile("([0-9]+) kişi × ([0-9]+) TL - ([0-9]+) çekim günü");
    private static final Pattern VAN = Pattern.compile("Günlük araç bedeli - ([1-9][0-9]*) çekim günü");
    private static final String PREFIX = "Örnek tahmin - ";

    // Only recognize the exact templates from the one-time sample import.
    static boolean active(Expense e) {
        if (e.getStatus()!=ExpenseStatus.PENDING || e.getCategory()==null) return false;
        if (e.getAutomatic()!=null) return e.getAutomatic();
        if (e.getRecipient()!=null || e.getNotes()==null || !e.getNotes().startsWith(PREFIX)) return false;
        String note=e.getNotes().substring(PREFIX.length());
        String title=e.getTitle();
        return switch(e.getCategory()) {
            case CAST -> "Oyuncu çalışma bedeli".equals(title) && note.matches("Tüm planlı ve onaylı oyuncular - [0-9]+ çekim günü");
            case CREW -> "Teknik ekip çalışma bedeli".equals(title) && note.matches("Tüm planlı ve onaylı ekip üyeleri - [0-9]+ çekim günü");
            case EQUIPMENT -> "Set ekipmanı kiralama".equals(title) && note.matches("[0-9]+ kaynak türü, tahmini birim fiyatlar - [0-9]+ çekim günü");
            case CATERING -> "Set öğünleri".equals(title) && MEAL.matcher(note).matches();
            case TRANSPORTATION -> "Çekim aracı ve transfer".equals(title) && VAN.matcher(note).matches();
            default -> false;
        };
    }

    private static BigDecimal unit(Expense e) {
        if (e.getAutomatic()!=null) return e.getUnitPrice();
        String note=e.getNotes().substring(PREFIX.length());
        var meal=MEAL.matcher(note);
        if (meal.matches()) return new BigDecimal(meal.group(2));
        var van=VAN.matcher(note);
        if (van.matches()) return e.getAmount().divide(new BigDecimal(van.group(1)),2,RoundingMode.HALF_UP);
        return null;
    }

    static int days(FilmProject project,List<ShootingSchedule> shoots) {
        Set<LocalDate> dates=new HashSet<>();
        for (var shoot:shoots) {
            if (shoot.getStatus()==ShootingStatus.CANCELLED || shoot.getStatus()==ShootingStatus.POSTPONED) continue;
            LocalDate end=shoot.getEndAt().minusNanos(1).toLocalDate();
            for (var day=shoot.getStartAt().toLocalDate(); !day.isAfter(end) && !day.isAfter(project.getEndDate()); day=day.plusDays(1))
                if (!day.isBefore(project.getStartDate())) dates.add(day);
        }
        return dates.size();
    }

    // Estimated daily rental prices in TL, identical to the original import.
    private static int rate(String name) {
        String n=name.toLowerCase(Locale.ROOT).replace('ı','i').replace("i̇","i").replace('ş','s').replace('ö','o');
        if(n.contains("drone")) return 1800;
        if(n.contains("kamera")) return 1250;
        if(n.contains("isik")) return 350;
        if(n.contains("mikrofon")) return 180;
        if(n.contains("tripod") || n.contains("reflektor")) return 90;
        if(n.contains("monitor")) return 280;
        return 250;
    }

    public List<Expense> calculate(FilmProject project,List<Expense> rows) {
        Long id=project.getId();
        int days=days(project,calendar.findByScene_FilmProject_IdOrderByStartAtAsc(id));
        var actors=cast.findByFilmProjectIdOrderByFullNameAsc(id).stream()
                .filter(a -> a.getStatus()==CastStatus.CONFIRMED || a.getStatus()==CastStatus.PLANNED).toList();
        var team=crew.findByFilmProjectIdOrderByFullNameAsc(id).stream()
                .filter(a -> a.getStatus()==CrewStatus.CONFIRMED || a.getStatus()==CrewStatus.PLANNED).toList();
        var items=gear.findByFilmProjectIdOrderByIdDesc(id).stream()
                .filter(g -> !"İade edildi".equals(g.getStatus())).toList();
        int people=actors.size()+team.size();
        return rows.stream().map(e -> {
            if (!active(e)) return e;
            BigDecimal price=unit(e);
            String detail;
            BigDecimal daily;
            switch(e.getCategory()) {
                case CAST -> {
                    daily=actors.stream().map(CastMember::getDailyRate).reduce(BigDecimal.ZERO,BigDecimal::add);
                    detail=actors.size()+" oyuncu";
                }
                case CREW -> {
                    daily=team.stream().map(CrewMember::getDailyRate).reduce(BigDecimal.ZERO,BigDecimal::add);
                    detail=team.size()+" ekip üyesi";
                }
                case EQUIPMENT -> {
                    daily=items.stream().map(g -> BigDecimal.valueOf(rate(g.getName())).multiply(BigDecimal.valueOf(g.getQuantity())))
                            .reduce(BigDecimal.ZERO,BigDecimal::add);
                    detail=items.size()+" kaynak türü, tahmini kira";
                }
                case CATERING -> {
                    daily=price.multiply(BigDecimal.valueOf(people));
                    detail=people+" kişi × "+price+" TL";
                }
                case TRANSPORTATION -> { daily=price; detail="Araç ve transfer"; }
                default -> { return e; }
            }
            // Never modify a managed JPA entity while calculating a forecast.
            var copy=e.toBuilder().automatic(true).unitPrice(price).build();
            if(e.getAutomatic()==null) copy.setNotes(null);
            if(days==0 || daily.signum()==0) {
                copy.setCalculation("Otomatik tahmin için "+(days==0?"çekim günü":"pozitif günlük bedel")+" yok. Kayıtlı tutar kullanıldı.");
            } else {
                copy.setAmount(daily.multiply(BigDecimal.valueOf(days)));
                copy.setCalculation("Otomatik tahmin · "+detail+" · "+daily+" TL/gün × "+days+" gün");
            }
            return copy;
        }).toList();
    }
}
