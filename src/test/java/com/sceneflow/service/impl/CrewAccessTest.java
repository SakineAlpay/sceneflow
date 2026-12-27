package com.sceneflow.service.impl;

import com.sceneflow.entity.User;
import com.sceneflow.enums.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CrewAccessTest {
    private final User account=User.builder().role(Role.CREW_MEMBER).active(true).email("crew@example.com").build();

    @Test void matchingEmail() {
        assertTrue(CrewAccessService.matches(account," Crew@example.com "));
        assertFalse(CrewAccessService.matches(account,"other@example.com"));
        assertFalse(CrewAccessService.matches(account,null));
    }

    @Test void inactiveAndDirectorCannotBeLinked() {
        account.setActive(false);
        assertFalse(CrewAccessService.matches(account,account.getEmail()));
        account.setActive(true);
        account.setRole(Role.DIRECTOR);
        assertFalse(CrewAccessService.matches(account,account.getEmail()));
    }

    @Test void reportsIncludeOnlyMatchingTests() {
        assertTrue(AiTestModule.ACCESS.matchesTest("com.sceneflow.integration.CrewAccessIntegrationTest"));
        assertTrue(AiTestModule.ACCESS.matchesTest("CrewAccessE2ETest"));
        assertTrue(AiTestModule.ACCESS.matchesTest("CrewAccessTest"));
        assertFalse(AiTestModule.ACCESS.matchesTest("ExpenseServiceTest"));
    }

    @Test void nextCallSkipsClosedOrExpiredShoots() {
        var now=java.time.LocalDateTime.of(2027,6,5,12,0);
        for(var status:ShootingStatus.values()) {
            var call=new CrewAccessService.Call(now.plusHours(1),now.plusHours(2),"Test","Set","",status,1L);
            assertEquals(status==ShootingStatus.PLANNED || status==ShootingStatus.IN_PROGRESS,call.upcoming(now));
            assertFalse(call.upcoming(now.plusHours(2)));
        }
    }
}
