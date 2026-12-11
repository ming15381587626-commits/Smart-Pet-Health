package com.smartpet.service;

import com.smartpet.domain.Account;
import com.smartpet.domain.Role;
import com.smartpet.repository.AccountRepository;
import com.smartpet.security.CurrentAccount;
import com.smartpet.security.CurrentUser;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 账号控制：注册、查看账号、启用或停用、建立管理员。
 * 密码统一用 BCrypt 加密后保存；登录核对仍由 AccountService 负责，本类不修改它。
 * 查看、启用或停用、建立管理员都要求当前登录身份是管理员，操作者编号取自 CurrentUser.find()。
 */
@Service
public class AccountAdminService {

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUser currentUser;

    public AccountAdminService(AccountRepository accountRepository,
                               PasswordEncoder passwordEncoder,
                               CurrentUser currentUser) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUser = currentUser;
    }

    /** 只接受主人和客服。登录名或密码为空、登录名重复时不保存。新账号为启用。 */
    public void register(String username, String rawPassword, String name, Role role) {
        if (isBlank(username)) {
            throw new IllegalArgumentException("登录名不能为空");
        }
        if (isBlank(rawPassword)) {
            throw new IllegalArgumentException("密码不能为空");
        }
        if (role != Role.OWNER && role != Role.STAFF) {
            throw new IllegalArgumentException("注册只能选择主人或客服，管理员账号由已有管理员建立");
        }
        String login = username.trim();
        if (accountRepository.findByUsername(login).isPresent()) {
            throw new IllegalArgumentException("登录名已被使用，请更换登录名");
        }
        accountRepository.save(new Account(null, login, passwordEncoder.encode(rawPassword),
                name == null ? "" : name.trim(), role, true));
    }

    /** 返回主人、客服和管理员及其启用状态。 */
    public List<AccountSummary> listAccounts() {
        requireAdmin();
        return accountRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(a -> new AccountSummary(a.getId(), a.getUsername(), a.getName(),
                        a.getRole(), a.isEnabled()))
                .toList();
    }

    /**
     * 启用或停用主人、客服账号。
     * 目标是当前管理员自己时必须拒绝，并保持启用。
     */
    public void setEnabled(Long accountId, boolean enabled) {
        CurrentAccount admin = requireAdmin();
        if (accountId == null) {
            throw new IllegalArgumentException("未选定账号");
        }
        if (!enabled && accountId.equals(admin.id())) {
            throw new IllegalArgumentException("不能停用当前正在使用的账号");
        }
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("账号不存在"));
        if (account.getRole() != Role.OWNER && account.getRole() != Role.STAFF) {
            throw new IllegalArgumentException("只能启用或停用主人和客服账号");
        }
        // 实体字段已冻结且没有修改方法，用同样的资料重建一条并保存
        accountRepository.save(new Account(account.getId(), account.getUsername(),
                account.getPassword(), account.getName(), account.getRole(), enabled));
    }

    /** 建立管理员。登录名或密码为空、登录名重复时不建立。 */
    public void createAdmin(String username, String rawPassword, String name) {
        requireAdmin();
        if (isBlank(username)) {
            throw new IllegalArgumentException("登录名不能为空");
        }
        if (isBlank(rawPassword)) {
            throw new IllegalArgumentException("密码不能为空");
        }
        String login = username.trim();
        if (accountRepository.findByUsername(login).isPresent()) {
            throw new IllegalArgumentException("登录名已被使用，请更换登录名");
        }
        accountRepository.save(new Account(null, login, passwordEncoder.encode(rawPassword),
                name == null ? "" : name.trim(), Role.ADMIN, true));
    }

    /** 当前身份必须是管理员；未登录或角色不符时拒绝。 */
    private CurrentAccount requireAdmin() {
        CurrentAccount current = currentUser.find()
                .orElseThrow(() -> new IllegalArgumentException("需要以管理员身份登录"));
        if (current.role() != Role.ADMIN) {
            throw new IllegalArgumentException("只有管理员可以管理账号");
        }
        return current;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
