package com.smartpet.web.account;

import com.smartpet.security.CurrentUser;
import com.smartpet.service.AccountAdminService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 账号管理界面：查看账号、启用或停用主人与客服、删除账号、建立管理员，路径使用 /accounts。
 * SecurityConfig 已限制 /accounts/** 只有 ADMIN 可访问，服务层再核对一次身份。
 * 本界面不修改档案和工单。可以改启用状态、删除没有关联记录的账号，或新增管理员。
 */
@Controller
@RequestMapping("/accounts")
public class AccountAdminController {

    private final AccountAdminService accountAdminService;
    private final CurrentUser currentUser;

    public AccountAdminController(AccountAdminService accountAdminService, CurrentUser currentUser) {
        this.accountAdminService = accountAdminService;
        this.currentUser = currentUser;
    }

    /** GET /accounts 账号列表。 */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("accounts", accountAdminService.listAccounts());
        model.addAttribute("currentId", currentUser.find().map(account -> account.id()).orElse(null));
        return "account/list";
    }

    /** POST /accounts/{id}/enable 启用主人或客服账号。 */
    @PostMapping("/{id}/enable")
    public String enable(@PathVariable Long id, RedirectAttributes ra) {
        return toggle(id, true, ra);
    }

    /** POST /accounts/{id}/disable 停用主人或客服账号；停用自己当前账号时拒绝。 */
    @PostMapping("/{id}/disable")
    public String disable(@PathVariable Long id, RedirectAttributes ra) {
        return toggle(id, false, ra);
    }

    /** POST /accounts/admins 建立管理员。登录名或密码为空、登录名重复时不建立。 */
    @PostMapping("/admins")
    public String createAdmin(@RequestParam(required = false) String username,
                              @RequestParam(required = false) String password,
                              @RequestParam(required = false) String name,
                              RedirectAttributes ra) {
        try {
            accountAdminService.createAdmin(username, password, name);
            ra.addFlashAttribute("message", "管理员账号已建立");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/accounts";
    }

    /** POST /accounts/{id}/delete 删除账号。不能删除当前账号，有档案或问诊记录时拒绝。 */
    @PostMapping("/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        try {
            accountAdminService.deleteAccount(id);
            ra.addFlashAttribute("message", "账号已删除");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/accounts";
    }

    private String toggle(Long id, boolean enabled, RedirectAttributes ra) {
        try {
            accountAdminService.setEnabled(id, enabled);
            ra.addFlashAttribute("message", enabled ? "账号已启用" : "账号已停用");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/accounts";
    }
}
