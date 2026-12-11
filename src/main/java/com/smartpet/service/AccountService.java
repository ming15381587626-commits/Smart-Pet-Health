package com.smartpet.service;

import com.smartpet.domain.Account;
import com.smartpet.repository.AccountRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * 账号控制中的登录。本类只做登录核对，其他模块不要再改它。
 * 注册、启停和建立管理员在 {@link AccountAdminService}。
 */
@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final PasswordEncoder passwordEncoder;

    public AccountService(AccountRepository accountRepository, PasswordEncoder passwordEncoder) {
        this.accountRepository = accountRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 核对登录名、密码和启用状态。失败时不写入任何数据。
     */
    public LoginResult login(String username, String rawPassword) {
        Account account = accountRepository.findByUsername(username).orElse(null);
        if (account == null || !passwordEncoder.matches(rawPassword, account.getPassword())) {
            throw new BadCredentialsLoginException();
        }
        if (!account.isEnabled()) {
            throw new DisabledAccountException();
        }
        return new LoginResult(account.getId(), account.getRole());
    }
}
