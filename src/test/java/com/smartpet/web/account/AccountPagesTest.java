package com.smartpet.web.account;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartpet.web.LoginController;

import com.smartpet.config.PasswordConfig;
import com.smartpet.config.SecurityConfig;
import com.smartpet.domain.Account;
import com.smartpet.domain.Role;
import com.smartpet.repository.AccountRepository;
import com.smartpet.repository.PetRepository;
import com.smartpet.repository.TicketMessageRepository;
import com.smartpet.repository.TicketRepository;
import com.smartpet.security.AccountAuthenticationProvider;
import com.smartpet.security.CurrentUser;
import com.smartpet.security.LoginPrincipal;
import com.smartpet.service.AccountAdminService;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** 注册页和账号管理页：地址、权限、成功和拒绝都走一遍页面。不连数据库。 */
@WebMvcTest({RegisterController.class, AccountAdminController.class, LoginController.class})
@Import({SecurityConfig.class, CurrentUser.class, AccountAdminService.class, PasswordConfig.class})
class AccountPagesTest {

    private static final long ADMIN_ID = 1L;
    private static final long OWNER_ID = 2L;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AccountAuthenticationProvider authenticationProvider;

    @MockitoBean
    private AccountRepository accounts;

    @MockitoBean
    private PetRepository pets;

    @MockitoBean
    private TicketRepository tickets;

    @MockitoBean
    private TicketMessageRepository messages;

    @Test
    void 未登录可以打开注册页() throws Exception {
        mvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"/register\"")))
                .andExpect(content().string(containsString("宠物主人")))
                .andExpect(content().string(containsString("问诊客服")));
    }

    @Test
    void 主人注册成功并保存启用账号() throws Exception {
        when(accounts.findByUsername("newowner")).thenReturn(Optional.empty());
        MockHttpSession guest = new MockHttpSession();
        CsrfToken csrf = loadRegisterCsrf(guest);

        mvc.perform(post("/register").session(guest)
                        .param(csrf.getParameterName(), csrf.getToken())
                        .param("username", "newowner")
                        .param("password", "pass123")
                        .param("name", "小张")
                        .param("role", "主人"))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("message", "注册成功，请使用新账号登录"));

        Account saved = captureSaved();
        assertEquals("newowner", saved.getUsername());
        assertEquals("小张", saved.getName());
        assertEquals(Role.OWNER, saved.getRole());
        assertTrue(saved.isEnabled());
    }

    @Test
    void 客服注册成功() throws Exception {
        when(accounts.findByUsername("newstaff")).thenReturn(Optional.empty());
        MockHttpSession guest = new MockHttpSession();
        CsrfToken csrf = loadRegisterCsrf(guest);

        mvc.perform(post("/register").session(guest)
                        .param(csrf.getParameterName(), csrf.getToken())
                        .param("username", "newstaff")
                        .param("password", "pass123")
                        .param("name", "小李")
                        .param("role", "客服"))
                .andExpect(redirectedUrl("/login"))
                .andExpect(flash().attribute("message", "注册成功，请使用新账号登录"));

        assertEquals(Role.STAFF, captureSaved().getRole());
    }

    @Test
    void 注册选管理员被拒绝且不保存() throws Exception {
        MockHttpSession guest = new MockHttpSession();
        CsrfToken csrf = loadRegisterCsrf(guest);

        mvc.perform(post("/register").session(guest)
                        .param(csrf.getParameterName(), csrf.getToken())
                        .param("username", "newadmin")
                        .param("password", "pass123")
                        .param("name", "小张")
                        .param("role", "管理员"))
                .andExpect(redirectedUrl("/register"));

        verify(accounts, never()).save(any());
    }

    @Test
    void 注册缺密码被拒绝且不保存() throws Exception {
        MockHttpSession guest = new MockHttpSession();
        CsrfToken csrf = loadRegisterCsrf(guest);

        mvc.perform(post("/register").session(guest)
                        .param(csrf.getParameterName(), csrf.getToken())
                        .param("username", "newowner")
                        .param("password", "")
                        .param("name", "小张")
                        .param("role", "主人"))
                .andExpect(redirectedUrl("/register"));

        verify(accounts, never()).save(any());
    }

    @Test
    void 未登录进入账号管理跳转登录页() throws Exception {
        mvc.perform(get("/accounts"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/login")));
    }

    @Test
    void 主人不能进入账号管理() throws Exception {
        mvc.perform(get("/accounts").session(session(OWNER_ID, Role.OWNER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void 管理员查看账号列表包含三种角色与启用状态() throws Exception {
        when(accounts.findAll(any(Sort.class))).thenReturn(List.of(
                new Account(ADMIN_ID, "admin", "hash", "管理员甲", Role.ADMIN, true),
                new Account(OWNER_ID, "owner", "hash", "主人乙", Role.OWNER, true),
                new Account(3L, "staff", "hash", "客服丙", Role.STAFF, false),
                new Account(5L, "admin2", "hash", "管理员乙", Role.ADMIN, true)));

        mvc.perform(get("/accounts").session(session(ADMIN_ID, Role.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("登录名")))
                .andExpect(content().string(containsString("管理员甲")))
                .andExpect(content().string(containsString("主人乙")))
                .andExpect(content().string(containsString("客服丙")))
                .andExpect(content().string(containsString("停用")))
                .andExpect(content().string(containsString("启用")))
                .andExpect(content().string(containsString("/accounts/2/delete")))
                .andExpect(content().string(containsString("/accounts/5/delete")))
                .andExpect(content().string(not(containsString("/accounts/1/delete"))))
                .andExpect(content().string(not(containsString("不在本界面停用"))));
    }

    @Test
    void 管理员停用主人账号() throws Exception {
        MockHttpSession admin = session(ADMIN_ID, Role.ADMIN);
        when(accounts.findById(OWNER_ID)).thenReturn(Optional.of(
                new Account(OWNER_ID, "owner", "hash", "主人乙", Role.OWNER, true)));
        CsrfToken csrf = loadAccountsCsrf(admin);

        mvc.perform(write("/accounts/2/disable", admin, csrf))
                .andExpect(redirectedUrl("/accounts"));

        Account saved = captureSaved();
        assertEquals(OWNER_ID, saved.getId());
        assertFalse(saved.isEnabled());
        assertEquals("hash", saved.getPassword());
    }

    @Test
    void 管理员启用已停用的客服账号() throws Exception {
        MockHttpSession admin = session(ADMIN_ID, Role.ADMIN);
        when(accounts.findById(3L)).thenReturn(Optional.of(
                new Account(3L, "staff", "hash", "客服丙", Role.STAFF, false)));
        CsrfToken csrf = loadAccountsCsrf(admin);

        mvc.perform(write("/accounts/3/enable", admin, csrf))
                .andExpect(redirectedUrl("/accounts"));

        assertTrue(captureSaved().isEnabled());
    }

    @Test
    void 管理员不能停用自己的账号() throws Exception {
        MockHttpSession admin = session(ADMIN_ID, Role.ADMIN);
        CsrfToken csrf = loadAccountsCsrf(admin);

        mvc.perform(write("/accounts/1/disable", admin, csrf))
                .andExpect(redirectedUrl("/accounts"));

        verify(accounts, never()).save(any());
    }

    @Test
    void 管理员建立新管理员() throws Exception {
        MockHttpSession admin = session(ADMIN_ID, Role.ADMIN);
        when(accounts.findByUsername("admin2")).thenReturn(Optional.empty());
        CsrfToken csrf = loadAccountsCsrf(admin);

        mvc.perform(write("/accounts/admins", admin, csrf)
                        .param("username", "admin2")
                        .param("password", "pass123")
                        .param("name", "管理员乙"))
                .andExpect(redirectedUrl("/accounts"));

        Account saved = captureSaved();
        assertEquals("admin2", saved.getUsername());
        assertEquals(Role.ADMIN, saved.getRole());
        assertTrue(saved.isEnabled());
    }

    @Test
    void 建立管理员登录名重复时不保存() throws Exception {
        MockHttpSession admin = session(ADMIN_ID, Role.ADMIN);
        when(accounts.findByUsername("admin2")).thenReturn(Optional.of(
                new Account(9L, "admin2", "hash", "管理员乙", Role.ADMIN, true)));
        CsrfToken csrf = loadAccountsCsrf(admin);

        mvc.perform(write("/accounts/admins", admin, csrf)
                        .param("username", "admin2")
                        .param("password", "pass123")
                        .param("name", "管理员丙"))
                .andExpect(redirectedUrl("/accounts"));

        verify(accounts, never()).save(any());
    }

    @Test
    void 登录页显示注册成功提示() throws Exception {
        mvc.perform(get("/login").flashAttr("message", "注册成功，请使用新账号登录"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("注册成功，请使用新账号登录")));
    }

    @Test
    void 管理员删除没有关联数据的账号() throws Exception {
        MockHttpSession admin = session(ADMIN_ID, Role.ADMIN);
        when(accounts.findById(OWNER_ID)).thenReturn(Optional.of(
                new Account(OWNER_ID, "owner", "hash", "主人乙", Role.OWNER, true)));
        when(pets.existsByOwnerId(OWNER_ID)).thenReturn(false);
        when(tickets.existsByOwnerId(OWNER_ID)).thenReturn(false);
        when(messages.existsByAuthorId(OWNER_ID)).thenReturn(false);
        CsrfToken csrf = loadAccountsCsrf(admin);

        mvc.perform(write("/accounts/2/delete", admin, csrf))
                .andExpect(redirectedUrl("/accounts"));

        verify(accounts).deleteById(OWNER_ID);
    }

    @Test
    void 不能删除默认管理员admin() throws Exception {
        MockHttpSession otherAdmin = session(5L, Role.ADMIN);
        when(accounts.findById(ADMIN_ID)).thenReturn(Optional.of(
                new Account(ADMIN_ID, "admin", "hash", "系统管理员", Role.ADMIN, true)));
        CsrfToken csrf = loadAccountsCsrf(otherAdmin);

        mvc.perform(write("/accounts/1/delete", otherAdmin, csrf))
                .andExpect(redirectedUrl("/accounts"));

        verify(accounts, never()).deleteById(any());
    }

    @Test
    void 管理员不能删除自己的账号() throws Exception {
        MockHttpSession admin = session(ADMIN_ID, Role.ADMIN);
        CsrfToken csrf = loadAccountsCsrf(admin);

        mvc.perform(write("/accounts/1/delete", admin, csrf))
                .andExpect(redirectedUrl("/accounts"));

        verify(accounts, never()).deleteById(any());
    }

    @Test
    void 仍有档案的账号不能删除() throws Exception {
        MockHttpSession admin = session(ADMIN_ID, Role.ADMIN);
        when(accounts.findById(OWNER_ID)).thenReturn(Optional.of(
                new Account(OWNER_ID, "owner", "hash", "主人乙", Role.OWNER, true)));
        when(pets.existsByOwnerId(OWNER_ID)).thenReturn(true);
        CsrfToken csrf = loadAccountsCsrf(admin);

        mvc.perform(write("/accounts/2/delete", admin, csrf))
                .andExpect(redirectedUrl("/accounts"));

        verify(accounts, never()).deleteById(any());
    }

    private CsrfToken loadRegisterCsrf(MockHttpSession session) throws Exception {
        var request = mvc.perform(get("/register").session(session))
                .andExpect(status().isOk()).andReturn().getRequest();
        return (CsrfToken) request.getAttribute(CsrfToken.class.getName());
    }

    private CsrfToken loadAccountsCsrf(MockHttpSession session) throws Exception {
        var request = mvc.perform(get("/accounts").session(session))
                .andExpect(status().isOk()).andReturn().getRequest();
        return (CsrfToken) request.getAttribute(CsrfToken.class.getName());
    }

    private static MockHttpServletRequestBuilder write(String url, MockHttpSession session, CsrfToken csrf) {
        return post(url).session(session).param(csrf.getParameterName(), csrf.getToken());
    }

    private static MockHttpSession session(long id, Role role) {
        var principal = new LoginPrincipal(id, "test-" + role.name(), role);
        var authentication = UsernamePasswordAuthenticationToken.authenticated(principal, null,
                AuthorityUtils.createAuthorityList("ROLE_" + role.name()));
        var session = new MockHttpSession();
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(authentication));
        return session;
    }

    private Account captureSaved() {
        ArgumentCaptor<Account> captor = ArgumentCaptor.forClass(Account.class);
        verify(accounts).save(captor.capture());
        return captor.getValue();
    }
}
