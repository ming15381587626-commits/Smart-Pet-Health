package com.smartpet.web;

import com.smartpet.security.CurrentAccount;
import com.smartpet.security.CurrentUser;
import com.smartpet.security.Role;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

/** 演示用登录入口（仅演示用，不属于档案模块，提交时不要复制）。
 *  登录后以主人身份进入 /pets 体验档案模块。
 */
@Controller
public class DemoLoginController {

    private final CurrentUser currentUser;

    public DemoLoginController(CurrentUser currentUser) {
        this.currentUser = currentUser;
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    /** 演示：任意账号密码都能以主人身份登录，账号编号固定为 1。 */
    @PostMapping("/login")
    public String login(@RequestParam(required = false, defaultValue = "owner") String username,
                        @RequestParam(required = false, defaultValue = "") String password) {
        currentUser.set(new CurrentAccount(1L, username, Role.OWNER));
        return "redirect:/pets";
    }

    @PostMapping("/logout")
    public String logout() {
        currentUser.clear();
        return "redirect:/login";
    }
}
