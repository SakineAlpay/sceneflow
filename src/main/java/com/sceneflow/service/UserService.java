package com.sceneflow.service;

import com.sceneflow.dto.RegisterRequest;
import com.sceneflow.entity.User;

public interface UserService {

    void register(RegisterRequest request);

    User findByEmail(String email);
}