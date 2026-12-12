package com.smartpet.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.smartpet.domain.Account;
import com.smartpet.domain.Role;
import com.smartpet.repository.AccountRepository;
import com.smartpet.repository.PetRepository;
import com.smartpet.repository.TicketMessageRepository;
import com.smartpet.repository.TicketRepository;
import com.smartpet.security.CurrentAccount;
import com.smartpet.security.CurrentUser;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/** 账号控制：注册、查看账号、启用或停用、删除、建立管理员。全部使用替身，不连数据库。 */
@ExtendWith(MockitoExtension.class)
class AccountAdminServiceTest {

    private static final long ADMIN_ID = 1L;

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private PetRepository petRepository;

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private TicketMessageRepository ticketMessageRepository;

    @Mock
    private CurrentUser currentUser;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AccountAdminService service;

    @BeforeEach
    void setUp() {
        service = new AccountAdminService(accountRepository, petRepository, ticketRepository,
                ticketMessageRepository, passwordEncoder, currentUser);
    }

    @Test
    void 注册成功保存启用账号且密码加密() {
        when(accountRepository.findByUsername("newowner")).thenReturn(Optional.empty());

        service.register("newowner", "pass123", "小张", Role.OWNER);

        Account saved = captureSaved();
        assertNull(saved.getId());
        assertEquals("newowner", saved.getUsername());
        assertEquals("小张", saved.getName());
        assertEquals(Role.OWNER, saved.getRole());
        assertTrue(saved.isEnabled());
        assertTrue(passwordEncoder.matches("pass123", saved.getPassword()));
    }

    @Test
    void 注册时登录名为空拒绝且不保存() {
        assertThrows(IllegalArgumentException.class,
                () -> service.register("  ", "pass123", "小张", Role.OWNER));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void 注册时密码为空拒绝且不保存() {
        assertThrows(IllegalArgumentException.class,
                () -> service.register("newowner", " ", "小张", Role.OWNER));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void 注册时登录名重复拒绝且不保存() {
        Account existing = new Account(7L, "owner", passwordEncoder.encode("admin123"),
                "已有主人", Role.OWNER, true);
        when(accountRepository.findByUsername("owner")).thenReturn(Optional.of(existing));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.register("owner", "pass123", "小张", Role.OWNER));
        assertTrue(error.getMessage().contains("已被使用"));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void 注册时选择管理员拒绝且不保存() {
        assertThrows(IllegalArgumentException.class,
                () -> service.register("newadmin", "pass123", "小张", Role.ADMIN));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void 查看账号返回主人客服和管理员() {
        adminLoggedIn();
        when(accountRepository.findAll(any(Sort.class))).thenReturn(List.of(
                new Account(1L, "admin", "hash", "管理员甲", Role.ADMIN, true),
                new Account(2L, "owner", "hash", "主人乙", Role.OWNER, true),
                new Account(3L, "staff", "hash", "客服丙", Role.STAFF, false)));

        List<AccountSummary> accounts = service.listAccounts();

        assertEquals(3, accounts.size());
        assertEquals(new AccountSummary(1L, "admin", "管理员甲", Role.ADMIN, true), accounts.get(0));
        assertEquals(new AccountSummary(2L, "owner", "主人乙", Role.OWNER, true), accounts.get(1));
        assertEquals(new AccountSummary(3L, "staff", "客服丙", Role.STAFF, false), accounts.get(2));
    }

    @Test
    void 非管理员不能查看账号() {
        when(currentUser.find()).thenReturn(Optional.of(new CurrentAccount(2L, Role.OWNER)));

        assertThrows(IllegalArgumentException.class, () -> service.listAccounts());
        verify(accountRepository, never()).findAll(any(Sort.class));
    }

    @Test
    void 未登录不能查看账号() {
        when(currentUser.find()).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.listAccounts());
    }

    @Test
    void 停用主人账号后保存为停用且资料不变() {
        adminLoggedIn();
        Account owner = new Account(2L, "owner", "hash", "主人乙", Role.OWNER, true);
        when(accountRepository.findById(2L)).thenReturn(Optional.of(owner));

        service.setEnabled(2L, false);

        Account saved = captureSaved();
        assertEquals(2L, saved.getId());
        assertEquals("owner", saved.getUsername());
        assertEquals("hash", saved.getPassword());
        assertEquals("主人乙", saved.getName());
        assertEquals(Role.OWNER, saved.getRole());
        assertFalse(saved.isEnabled());
    }

    @Test
    void 启用已停用的客服账号() {
        adminLoggedIn();
        Account staff = new Account(3L, "staff", "hash", "客服丙", Role.STAFF, false);
        when(accountRepository.findById(3L)).thenReturn(Optional.of(staff));

        service.setEnabled(3L, true);

        assertTrue(captureSaved().isEnabled());
    }

    @Test
    void 管理员不能停用自己当前账号() {
        adminLoggedIn();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.setEnabled(ADMIN_ID, false));
        assertTrue(error.getMessage().contains("当前"));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void 不能停用其他管理员账号() {
        adminLoggedIn();
        Account otherAdmin = new Account(5L, "admin2", "hash", "管理员乙", Role.ADMIN, true);
        when(accountRepository.findById(5L)).thenReturn(Optional.of(otherAdmin));

        assertThrows(IllegalArgumentException.class, () -> service.setEnabled(5L, false));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void 非管理员不能停用账号() {
        when(currentUser.find()).thenReturn(Optional.of(new CurrentAccount(2L, Role.OWNER)));

        assertThrows(IllegalArgumentException.class, () -> service.setEnabled(3L, false));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void 账号不存在时拒绝() {
        adminLoggedIn();
        when(accountRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.setEnabled(99L, false));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void 建立管理员成功且为启用() {
        adminLoggedIn();
        when(accountRepository.findByUsername("newadmin")).thenReturn(Optional.empty());

        service.createAdmin("newadmin", "pass123", "管理员丁");

        Account saved = captureSaved();
        assertEquals("newadmin", saved.getUsername());
        assertEquals("管理员丁", saved.getName());
        assertEquals(Role.ADMIN, saved.getRole());
        assertTrue(saved.isEnabled());
        assertTrue(passwordEncoder.matches("pass123", saved.getPassword()));
    }

    @Test
    void 建立管理员时登录名为空拒绝() {
        adminLoggedIn();

        assertThrows(IllegalArgumentException.class,
                () -> service.createAdmin("", "pass123", "管理员丁"));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void 建立管理员时密码为空拒绝() {
        adminLoggedIn();

        assertThrows(IllegalArgumentException.class,
                () -> service.createAdmin("newadmin", "", "管理员丁"));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void 建立管理员时登录名重复拒绝() {
        adminLoggedIn();
        Account existing = new Account(4L, "admin2", "hash", "管理员乙", Role.ADMIN, true);
        when(accountRepository.findByUsername("admin2")).thenReturn(Optional.of(existing));

        assertThrows(IllegalArgumentException.class,
                () -> service.createAdmin("admin2", "pass123", "管理员丁"));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void 非管理员不能建立管理员() {
        when(currentUser.find()).thenReturn(Optional.of(new CurrentAccount(2L, Role.STAFF)));

        assertThrows(IllegalArgumentException.class,
                () -> service.createAdmin("newadmin", "pass123", "管理员丁"));
        verify(accountRepository, never()).save(any());
    }

    @Test
    void 删除没有关联数据的账号() {
        adminLoggedIn();
        when(accountRepository.findById(2L)).thenReturn(Optional.of(
                new Account(2L, "owner", "hash", "主人乙", Role.OWNER, true)));

        service.deleteAccount(2L);

        verify(accountRepository).deleteById(2L);
    }

    @Test
    void 可以删除其他管理员() {
        adminLoggedIn();
        when(accountRepository.findById(5L)).thenReturn(Optional.of(
                new Account(5L, "admin2", "hash", "管理员乙", Role.ADMIN, true)));

        service.deleteAccount(5L);

        verify(accountRepository).deleteById(5L);
    }

    @Test
    void 不能删除默认管理员() {
        when(currentUser.find()).thenReturn(Optional.of(new CurrentAccount(5L, Role.ADMIN)));
        when(accountRepository.findById(1L)).thenReturn(Optional.of(
                new Account(1L, "admin", "hash", "系统管理员", Role.ADMIN, true)));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.deleteAccount(1L));
        assertTrue(error.getMessage().contains("默认管理员"));
        verify(accountRepository, never()).deleteById(any());
    }

    @Test
    void 不能删除自己当前账号() {
        adminLoggedIn();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.deleteAccount(ADMIN_ID));
        assertTrue(error.getMessage().contains("当前"));
        verify(accountRepository, never()).deleteById(any());
    }

    @Test
    void 仍有档案或问诊记录时不删除() {
        adminLoggedIn();
        when(accountRepository.findById(2L)).thenReturn(Optional.of(
                new Account(2L, "owner", "hash", "主人乙", Role.OWNER, true)));
        when(petRepository.existsByOwnerId(2L)).thenReturn(true);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.deleteAccount(2L));
        assertTrue(error.getMessage().contains("不能删除"));
        verify(accountRepository, never()).deleteById(any());
    }

    @Test
    void 账号不存在时不能删除() {
        adminLoggedIn();
        when(accountRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.deleteAccount(99L));
        verify(accountRepository, never()).deleteById(any());
    }

    @Test
    void 非管理员不能删除账号() {
        when(currentUser.find()).thenReturn(Optional.of(new CurrentAccount(2L, Role.OWNER)));

        assertThrows(IllegalArgumentException.class, () -> service.deleteAccount(3L));
        verify(accountRepository, never()).deleteById(any());
    }

    private void adminLoggedIn() {
        when(currentUser.find()).thenReturn(Optional.of(new CurrentAccount(ADMIN_ID, Role.ADMIN)));
    }

    private Account captureSaved() {
        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accountRepository).save(captor.capture());
        return captor.getValue();
    }
}
