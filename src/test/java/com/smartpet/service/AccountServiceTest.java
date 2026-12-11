package com.smartpet.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartpet.domain.Account;
import com.smartpet.domain.Role;
import com.smartpet.repository.AccountRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AccountService accountService;

    @BeforeEach
    void setUp() {
        accountService = new AccountService(accountRepository, passwordEncoder);
    }

    @Test
    void 口令正确且已启用时返回角色() {
        Account account = account(Role.ADMIN, true);
        when(accountRepository.findByUsername("admin")).thenReturn(Optional.of(account));

        LoginResult result = accountService.login("admin", "admin123");

        assertEquals(1L, result.id());
        assertEquals(Role.ADMIN, result.role());
        verify(accountRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void 口令错误时拒绝并且不改数据() {
        Account account = account(Role.OWNER, true);
        when(accountRepository.findByUsername("owner")).thenReturn(Optional.of(account));

        assertThrows(BadCredentialsLoginException.class, () -> accountService.login("owner", "wrong"));
        verify(accountRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void 账号不存在时按口令错误拒绝() {
        when(accountRepository.findByUsername("missing")).thenReturn(Optional.empty());

        assertThrows(BadCredentialsLoginException.class, () -> accountService.login("missing", "admin123"));
    }

    @Test
    void 已停用时拒绝() {
        Account account = account(Role.STAFF, false);
        when(accountRepository.findByUsername("staff")).thenReturn(Optional.of(account));

        assertThrows(DisabledAccountException.class, () -> accountService.login("staff", "admin123"));
        verify(accountRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    private Account account(Role role, boolean enabled) {
        return new Account(1L, "name", passwordEncoder.encode("admin123"), "姓名", role, enabled);
    }
}
