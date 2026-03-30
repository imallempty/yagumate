package com.yagumate.yagumate.controller;


import com.yagumate.yagumate.entity.User;
import com.yagumate.yagumate.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService){
        this.userService = userService;
    }

    // 전체 유저 조회
    @GetMapping
    public List<User> getAllUsers(){
        return userService.getAllUsers();
    }
}
