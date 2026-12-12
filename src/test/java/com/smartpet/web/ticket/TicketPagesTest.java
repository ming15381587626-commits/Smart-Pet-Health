package com.smartpet.web.ticket;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.smartpet.config.SecurityConfig;
import com.smartpet.domain.MessageKind;
import com.smartpet.domain.Role;
import com.smartpet.domain.Ticket;
import com.smartpet.domain.TicketMessage;
import com.smartpet.domain.TicketStatus;
import com.smartpet.repository.TicketMessageRepository;
import com.smartpet.repository.TicketPetRepository;
import com.smartpet.repository.TicketRepository;
import com.smartpet.security.AccountAuthenticationProvider;
import com.smartpet.security.CurrentUser;
import com.smartpet.security.LoginPrincipal;
import com.smartpet.service.HealthRecordView;
import com.smartpet.service.PetArchiveQuery;
import com.smartpet.service.PetArchiveView;
import com.smartpet.service.TicketService;
import com.smartpet.web.HomeController;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@WebMvcTest({TicketController.class, HomeController.class})
@Import({SecurityConfig.class, CurrentUser.class, TicketService.class})
class TicketPagesTest {
    private static final long OWNER_ID = 1L;
    private static final long STAFF_ID = 2L;
    private static final long TICKET_ID = 17L;
    private static final long PET_ID = 19L;

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private AccountAuthenticationProvider authenticationProvider;
    @MockitoBean
    private TicketRepository tickets;
    @MockitoBean
    private TicketMessageRepository messages;
    @MockitoBean
    private TicketPetRepository pets;
    @MockitoBean
    private PetArchiveQuery archives;

    @Test
    void 主人首页进入工单列表并显示自己的可选宠物() throws Exception {
        MockHttpSession owner = session(OWNER_ID, Role.OWNER);
        Ticket pending = ticket(TicketStatus.PENDING);
        when(tickets.findAllByOwnerIdOrderByIdDesc(OWNER_ID)).thenReturn(List.of(pending));
        when(pets.findAllByOwnerIdOrderByNameAscIdAsc(OWNER_ID)).thenReturn(List.of(new TicketPetRepository.Option() {
            @Override
            public Long getId() {
                return PET_ID;
            }

            @Override
            public String getName() {
                return "团团";
            }
        }));

        mvc.perform(get("/home/owner").session(owner))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/tickets\"")));
        mvc.perform(get("/tickets").session(owner))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("发起问诊")))
                .andExpect(content().string(containsString("团团")))
                .andExpect(content().string(containsString("href=\"/tickets/17\"")));
    }

    @Test
    void 客服首页进入包含已结束工单的列表() throws Exception {
        MockHttpSession staff = session(STAFF_ID, Role.STAFF);
        when(tickets.findAllByOrderByIdDesc()).thenReturn(List.of(ticket(TicketStatus.CLOSED)));
        mvc.perform(get("/home/staff").session(staff))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/tickets\"")));
        mvc.perform(get("/tickets").session(staff))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("已结束")))
                .andExpect(content().string(not(containsString("发起问诊"))));
    }

    @Test
    void 主人提交工单后可以从详情页撤回待受理工单() throws Exception {
        MockHttpSession owner = session(OWNER_ID, Role.OWNER);
        Ticket pending = ticket(TicketStatus.PENDING);
        when(pets.existsByIdAndOwnerId(PET_ID, OWNER_ID)).thenReturn(true);
        when(tickets.save(any(Ticket.class))).thenReturn(pending);
        when(tickets.findById(TICKET_ID)).thenReturn(Optional.of(pending));
        when(tickets.findByIdForUpdate(TICKET_ID)).thenReturn(Optional.of(pending));

        CsrfToken csrf = loadCsrf(owner);
        mvc.perform(write("/tickets", owner, csrf).param("petId", "19").param("symptom", "食欲下降"))
                .andExpect(redirectedUrl("/tickets/17"));
        mvc.perform(get("/tickets/17").session(owner))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"/tickets/17/withdraw\"")))
                .andExpect(content().string(not(containsString("action=\"/tickets/17/supplement\""))));
        mvc.perform(write("/tickets/17/withdraw", owner, csrf)).andExpect(redirectedUrl("/tickets"));
        verify(tickets).delete(pending);
    }

    @Test
    void 主人补充说明后客服可以结束处理中的工单() throws Exception {
        MockHttpSession owner = session(OWNER_ID, Role.OWNER);
        MockHttpSession staff = session(STAFF_ID, Role.STAFF);
        Ticket processing = ticket(TicketStatus.IN_PROGRESS);
        when(tickets.findById(TICKET_ID)).thenReturn(Optional.of(processing));
        when(tickets.findByIdForUpdate(TICKET_ID)).thenReturn(Optional.of(processing));

        mvc.perform(get("/tickets/17").session(owner))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"/tickets/17/supplement\"")));
        mvc.perform(write("/tickets/17/supplement", owner, loadCsrf(owner)).param("content", "今天开始进食"))
                .andExpect(redirectedUrl("/tickets/17"));
        assertEquals(TicketStatus.IN_PROGRESS, processing.getStatus());
        verify(messages).save(any(TicketMessage.class));

        mvc.perform(get("/tickets/17").session(staff))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("action=\"/tickets/17/close\"")));
        mvc.perform(write("/tickets/17/close", staff, loadCsrf(staff)))
                .andExpect(redirectedUrl("/tickets/17"));
        assertEquals(TicketStatus.CLOSED, processing.getStatus());
    }

    @Test
    void 显示健康记录后才接受回复并在保存前复查() throws Exception {
        MockHttpSession staff = session(STAFF_ID, Role.STAFF);
        Ticket pending = ticket(TicketStatus.PENDING);
        when(tickets.findById(TICKET_ID)).thenReturn(Optional.of(pending));
        when(tickets.findByIdForUpdate(TICKET_ID)).thenReturn(Optional.of(pending));
        var record = new HealthRecordView(4L, "体重", LocalDate.of(2026, 12, 10), "4.5 千克");
        var archive = new PetArchiveView(PET_ID, OWNER_ID, "团团", "猫", null, null, null, null, List.of(record));
        when(archives.findByPetId(PET_ID)).thenReturn(Optional.of(archive));

        CsrfToken csrf = loadCsrf(staff);
        String replyUrl = "/tickets/17/reply";
        mvc.perform(write(replyUrl, staff, csrf).param("content", "先提交试试"))
                .andExpect(status().isConflict());
        verifyNoInteractions(archives, messages);

        mvc.perform(get("/tickets/17").session(staff))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("团团")))
                .andExpect(content().string(containsString("4.5 千克")))
                .andExpect(content().string(containsString("action=\"/tickets/17/reply\"")))
                .andExpect(content().string(not(containsString("action=\"/tickets/17/close\""))));
        mvc.perform(write(replyUrl, staff, csrf).param("content", "已阅读记录"))
                .andExpect(redirectedUrl("/tickets/17"));
        mvc.perform(write(replyUrl, staff, csrf).param("content", "重复提交"))
                .andExpect(status().isConflict());
        verify(archives, times(2)).findByPetId(PET_ID);
        verify(messages).save(any(TicketMessage.class));
        assertEquals(TicketStatus.IN_PROGRESS, pending.getStatus());
    }

    @Test
    void 档案查阅失败时隐藏回复入口有空档案时可以回复() throws Exception {
        MockHttpSession staff = session(STAFF_ID, Role.STAFF);
        when(tickets.findById(TICKET_ID)).thenReturn(Optional.of(ticket(TicketStatus.PENDING)));
        var archive = new PetArchiveView(PET_ID, OWNER_ID, "团团", "猫", null, null, null, null, List.of());
        when(archives.findByPetId(PET_ID)).thenReturn(Optional.empty()).thenReturn(Optional.of(archive));
        mvc.perform(get("/tickets/17").session(staff))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("关联档案暂时无法查阅")))
                .andExpect(content().string(not(containsString("action=\"/tickets/17/reply\""))));
        mvc.perform(get("/tickets/17").session(staff))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("暂无健康记录")))
                .andExpect(content().string(containsString("action=\"/tickets/17/reply\"")));
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = {"OWNER", "STAFF"})
    void 双方只能回看已结束工单(Role role) throws Exception {
        long accountId = role == Role.OWNER ? OWNER_ID : STAFF_ID;
        Ticket closed = ticket(TicketStatus.CLOSED);
        when(tickets.findById(TICKET_ID)).thenReturn(Optional.of(closed));
        TicketMessage reply = new TicketMessage(TICKET_ID, STAFF_ID, MessageKind.REPLY, "<已回复>",
                LocalDateTime.of(2026, 12, 11, 10, 30));
        when(messages.findAllByTicketIdOrderByCreatedAtAscIdAsc(TICKET_ID)).thenReturn(List.of(reply));
        mvc.perform(get("/tickets/17").session(session(accountId, role)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("&lt;已回复&gt;")))
                .andExpect(content().string(containsString("2026-12-11 10:30:00")))
                .andExpect(content().string(not(containsString("method=\"post\""))));
        verifyNoInteractions(archives);
    }

    @Test
    void 未登录管理员和其他主人不能看到工单() throws Exception {
        when(tickets.findById(TICKET_ID)).thenReturn(Optional.of(ticket(TicketStatus.PENDING)));
        mvc.perform(get("/tickets/17")).andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", endsWith("/login")));
        mvc.perform(get("/tickets/17").session(session(4L, Role.ADMIN))).andExpect(status().isForbidden());
        mvc.perform(get("/tickets/17").session(session(5L, Role.OWNER)))
                .andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString("食欲下降"))));
        verifyNoInteractions(archives, messages);
    }

    private CsrfToken loadCsrf(MockHttpSession session) throws Exception {
        var request = mvc.perform(get("/tickets").session(session))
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

    private static Ticket ticket(TicketStatus status) {
        Ticket ticket = new Ticket(PET_ID, OWNER_ID, "食欲下降");
        ReflectionTestUtils.setField(ticket, "id", TICKET_ID);
        ReflectionTestUtils.setField(ticket, "status", status);
        return ticket;
    }
}
