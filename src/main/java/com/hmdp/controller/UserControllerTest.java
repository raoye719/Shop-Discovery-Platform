package com.hmdp.controller;

import com.hmdp.dto.Result;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.User;
import com.hmdp.entity.VoucherOrder;
import com.hmdp.service.IUserService;
import com.hmdp.service.impl.UserServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

@RestController
@RequestMapping("/userTest")
@Slf4j
public class UserControllerTest {

    @Resource
    private IUserService userService;


    @PostMapping("/resigiter")
    public Result resigiter(@RequestBody User user) {
        userService.createUserWithPhone(user.getPhone());
        return Result.ok();
    }

}
