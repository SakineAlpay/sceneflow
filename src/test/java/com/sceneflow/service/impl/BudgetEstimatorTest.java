package com.sceneflow.service.impl;

import com.sceneflow.entity.*;
import com.sceneflow.enums.*;
import com.sceneflow.repository.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

class BudgetEstimatorTest {
    final CastMemberRepository cast=mock(CastMemberRepository.class);
    final CrewMemberRepository crew=mock(CrewMemberRepository.class);
    final EquipmentRepository gear=mock(EquipmentRepository.class);
    final ShootingScheduleRepository cal=mock(ShootingScheduleRepository.class);
    final BudgetEstimator estimator=new BudgetEstimator(cast,crew,cal,gear);
    final LocalDate day=LocalDate.of(2027,1,1);
    final FilmProject film=FilmProject.builder().id(7L).startDate(day).endDate(day.plusDays(8)).build();

    ShootingSchedule shoot(int start,int end,ShootingStatus status){
        return ShootingSchedule.builder().startAt(day.atStartOfDay().plusHours(start))
                .endAt(day.atStartOfDay().plusHours(end)).status(status).build();
    }

    Expense actorExpense(){
        return Expense.builder().title("Oyuncu çalışma bedeli").category(ExpenseCategory.CAST)
                .notes("Örnek tahmin - Tüm planlı ve onaylı oyuncular - 7 çekim günü")
                .status(ExpenseStatus.PENDING).amount(BigDecimal.TEN).build();
    }

    @Test void uniqueDaysAndMidnight(){
        assertEquals(2,BudgetEstimator.days(film,List.of(shoot(1,4,ShootingStatus.COMPLETED),
                shoot(8,24,ShootingStatus.PLANNED),shoot(48,50,ShootingStatus.CANCELLED),
                shoot(72,77,ShootingStatus.POSTPONED),shoot(23,26,ShootingStatus.IN_PROGRESS))));
        assertEquals(1,BudgetEstimator.days(film,List.of(shoot(9,24,ShootingStatus.PLANNED))));
    }

    @Test void refreshesWithoutWritingToOriginal(){
        var actor=CastMember.builder().status(CastStatus.CONFIRMED).dailyRate(BigDecimal.valueOf(100)).build();
        when(cast.findByFilmProjectIdOrderByFullNameAsc(7L)).thenReturn(List.of(actor));
        when(cal.findByScene_FilmProject_IdOrderByStartAtAsc(7L)).thenReturn(List.of(shoot(9,26,ShootingStatus.PLANNED)));
        var original=actorExpense();
        assertEquals(200,estimator.calculate(film,List.of(original)).get(0).getAmount().intValueExact());
        actor.setDailyRate(BigDecimal.valueOf(175));
        assertEquals(350,estimator.calculate(film,List.of(original)).get(0).getAmount().intValueExact());
        assertEquals(BigDecimal.TEN,original.getAmount());
    }

    @Test void fixedPaymentsAndFallback(){
        var row=actorExpense();
        assertEquals(BigDecimal.TEN,estimator.calculate(film,List.of(row)).get(0).getAmount());
        assertFalse(BudgetEstimator.active(row.toBuilder().status(ExpenseStatus.PAID).build()));
        assertFalse(BudgetEstimator.active(row.toBuilder().status(ExpenseStatus.CANCELLED).build()));
        assertFalse(BudgetEstimator.active(row.toBuilder().automatic(false).build()));
        assertFalse(BudgetEstimator.active(row.toBuilder().notes("Manuel").build()));
    }

    @Test void dailyCosts(){
        when(cal.findByScene_FilmProject_IdOrderByStartAtAsc(7L)).thenReturn(List.of(shoot(9,26,ShootingStatus.PLANNED)));
        var item=new Equipment(); item.setQuantity(2); item.setName("LED ışık seti");
        when(gear.findByFilmProjectIdOrderByIdDesc(7L)).thenReturn(List.of(item));
        when(crew.findByFilmProjectIdOrderByFullNameAsc(7L)).thenReturn(List.of(
                CrewMember.builder().status(CrewStatus.PLANNED).dailyRate(BigDecimal.valueOf(700)).build(),
                CrewMember.builder().status(CrewStatus.CANCELLED).dailyRate(BigDecimal.TEN).build()));
        var row=actorExpense();
        var results=estimator.calculate(film,List.of(
                row.toBuilder().automatic(true).category(ExpenseCategory.CREW).build(),
                row.toBuilder().automatic(true).category(ExpenseCategory.EQUIPMENT).build(),
                row.toBuilder().category(ExpenseCategory.CATERING).title("Set öğünleri")
                    .notes("Örnek tahmin - 4 kişi × 200 TL - 1 çekim günü").build(),
                row.toBuilder().category(ExpenseCategory.TRANSPORTATION).title("Çekim aracı ve transfer")
                    .notes("Örnek tahmin - Günlük araç bedeli - 2 çekim günü").build()));
        assertEquals(List.of(1400,1400,400,10),results.stream().map(x->x.getAmount().intValueExact()).toList());
    }
}