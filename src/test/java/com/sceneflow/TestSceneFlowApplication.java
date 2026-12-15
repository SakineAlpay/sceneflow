package com.sceneflow;

import org.springframework.boot.SpringApplication;

public class TestSceneFlowApplication {

    public static void main(String[] args) {
        SpringApplication.from(SceneFlowApplication::main).with(TestcontainersConfiguration.class).run(args);
    }

}
