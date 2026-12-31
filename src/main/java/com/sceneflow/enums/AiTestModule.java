package com.sceneflow.enums;

import java.util.List;

public enum AiTestModule {

    ALL("Tüm Proje", List.of(), List.of()),

    AUTH("Kullanıcı Yönetimi",
            List.of("UserServiceTest", "CustomUserDetailsServiceTest"),
            List.of("UserServiceImpl", "CustomUserDetailsService")),

    PROJECT("Film Projeleri",
            List.of("FilmProjectServiceTest", "FilmProjectControllerTest", "EquipmentControllerTest"),
            List.of("FilmProjectServiceImpl")),

    SCENE("Sahne Yönetimi",
            List.of(
                    "SceneServiceTest",
                    "SceneIntegrationTest",
                    "SceneE2ETest"
            ),
            List.of("SceneServiceImpl")),

    CAST("Oyuncu Yönetimi",
            List.of(
                    "CastMemberServiceTest",
                    "CastMemberIntegrationTest",
                    "CastMemberE2ETest"
            ),
            List.of("CastMemberServiceImpl")),

    CREW("Prodüksiyon Ekibi",
            List.of(
                    "CrewMemberServiceTest",
                    "CrewMemberServiceIT",
                    "CrewMemberE2ETest"
            ),
            List.of("CrewMemberServiceImpl")),

    ACCESS("Ekip Merkezi ve Sahne Atamaları",
            List.of("CrewAccessTest","CrewAccessIntegrationTest","CrewAccessE2ETest"),
            List.of("CrewAccessService", "CrewProfileService")),

    SCHEDULE("Çekim Takvimi",
            List.of(
                    "ShootingScheduleServiceTest",
                    "ShootingScheduleIntegrationTest",
                    "ShootingScheduleE2ETest"
            ),
            List.of("ShootingScheduleServiceImpl")),

    BUDGET("Bütçe Yönetimi",
            List.of(
                    "ExpenseServiceTest",
                    "GeneratedServiceTest",
                    "ExpenseIntegrationTest",
                    "ExpenseE2ETest"
            ),
            List.of("ExpenseServiceImpl"));

    private final String label;
    private final List<String> testClasses;
    private final List<String> sourceClasses;

    AiTestModule(
            String label,
            List<String> testClasses,
            List<String> sourceClasses) {

        this.label = label;
        this.testClasses = testClasses;
        this.sourceClasses = sourceClasses;
    }

    public String getLabel() {
        return label;
    }

    public List<String> getTestClasses() {
        return testClasses;
    }

    public List<String> getSourceClasses() {
        return sourceClasses;
    }

    public boolean matchesTest(String className) {

        if (this == ALL) {
            return true;
        }

        String simpleName = className.substring(
                className.lastIndexOf('.') + 1);

        return testClasses.contains(simpleName);
    }
}