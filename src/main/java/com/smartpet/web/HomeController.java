package com.smartpet.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** 三个角色的空首页。各业务模块以后把自己的入口加到对应页面。 */
@Controller
public class HomeController {

    @GetMapping("/home/owner")
    public String owner() {
        return "home/owner";
    }

    @GetMapping("/home/staff")
    public String staff() {
        return "home/staff";
    }

    @GetMapping("/home/admin")
    public String admin() {
        return "home/admin";
    }
}
