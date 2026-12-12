package com.smartpet.web.account;

import com.smartpet.domain.Role;
import com.smartpet.service.AccountAdminService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 注册页面：GET /register 显示表单，POST /register 提交。
 * 未登录也可以访问。角色只提供主人和客服两项，管理员由已有管理员在账号管理中建立。
 */
@Controller
public class RegisterController {

    private final AccountAdminService accountAdminService;

    public RegisterController(AccountAdminService accountAdminService) {
        this.accountAdminService = accountAdminService;
    }

    /** GET /register 注册表单。 */
    @GetMapping("/register")
    public String form(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new RegisterForm());
        }
        return "account/register";
    }

    /** POST /register 提交注册。登录名或密码为空、登录名重复、选择管理员时不保存。 */
    @PostMapping("/register")
    public String submit(@ModelAttribute("form") RegisterForm form, RedirectAttributes ra) {
        try {
            accountAdminService.register(form.getUsername(), form.getPassword(),
                    form.getName(), parseRole(form.getRole()));
            ra.addFlashAttribute("message", "注册成功，请使用新账号登录");
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("form", form);
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/register";
        }
    }

    private static Role parseRole(String label) {
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("请选择角色：主人或客服");
        }
        return Role.fromLabel(label.trim());
    }

    /** 注册表单。密码只在提交时读取，不写回页面。 */
    public static class RegisterForm {
        private String username;
        private String password;
        private String name;
        private String role;

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getRole() { return role; }
        public void setRole(String role) { this.role = role; }
    }
}
