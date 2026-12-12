package com.smartpet.service;

import static com.smartpet.service.TicketRejectedException.Reason.ARCHIVE_UNAVAILABLE;
import static com.smartpet.service.TicketRejectedException.Reason.INVALID_INPUT;
import static com.smartpet.service.TicketRejectedException.Reason.INVALID_STATE;
import static com.smartpet.service.TicketRejectedException.Reason.NOT_FOUND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.smartpet.domain.MessageKind;
import com.smartpet.domain.Role;
import com.smartpet.domain.Ticket;
import com.smartpet.domain.TicketMessage;
import com.smartpet.domain.TicketStatus;
import com.smartpet.repository.TicketMessageRepository;
import com.smartpet.repository.TicketPetRepository;
import com.smartpet.repository.TicketRepository;
import com.smartpet.security.CurrentAccount;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {
    private static final CurrentAccount OWNER = new CurrentAccount(1L, Role.OWNER);
    private static final CurrentAccount OTHER_OWNER = new CurrentAccount(2L, Role.OWNER);
    private static final CurrentAccount STAFF = new CurrentAccount(3L, Role.STAFF);
    private static final CurrentAccount ADMIN = new CurrentAccount(4L, Role.ADMIN);
    private static final long TICKET_ID = 21L;
    private static final long PET_ID = 35L;

    @Mock
    private TicketRepository tickets;
    @Mock
    private TicketMessageRepository messages;
    @Mock
    private TicketPetRepository pets;
    @Mock
    private PetArchiveQuery archives;

    private TicketService service;

    @BeforeEach
    void setUp() {
        service = new TicketService(tickets, messages, pets, archives);
    }

    @Test
    void 主人选择自己的宠物后生成待受理工单() {
        when(pets.existsByIdAndOwnerId(PET_ID, OWNER.id())).thenReturn(true);
        when(tickets.save(any(Ticket.class))).thenAnswer(invocation -> {
            Ticket saved = invocation.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", TICKET_ID);
            return saved;
        });

        assertEquals(TICKET_ID, service.create(OWNER, PET_ID, " 食欲下降 "));
        ArgumentCaptor<Ticket> ticket = ArgumentCaptor.forClass(Ticket.class);
        verify(tickets).save(ticket.capture());
        assertEquals(PET_ID, ticket.getValue().getPetId());
        assertEquals(OWNER.id(), ticket.getValue().getOwnerId());
        assertEquals("食欲下降", ticket.getValue().getSymptom());
        assertEquals(TicketStatus.PENDING, ticket.getValue().getStatus());
    }

    @Test
    void 不选择宠物或尝试选择他人宠物时不创建工单() {
        rejected(INVALID_INPUT, () -> service.create(OWNER, null, "食欲下降"));
        rejected(INVALID_INPUT, () -> service.create(OTHER_OWNER, PET_ID, "食欲下降"));
        verify(pets).existsByIdAndOwnerId(PET_ID, OTHER_OWNER.id());
        verifyNoInteractions(tickets);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void 症状为空时不创建工单(String symptom) {
        rejected(INVALID_INPUT, () -> service.create(OWNER, PET_ID, symptom));
        verifyNoInteractions(tickets, pets);
    }

    @Test
    void 症状超过现有字段长度时拒绝() {
        rejected(INVALID_INPUT, () -> service.create(OWNER, PET_ID, "长".repeat(501)));
        verifyNoInteractions(tickets, pets);
    }

    @Test
    void 主人只按自己编号读取工单和可选宠物() {
        Ticket ticket = ticket(TicketStatus.PENDING);
        when(tickets.findAllByOwnerIdOrderByIdDesc(OWNER.id())).thenReturn(List.of(ticket));

        assertEquals(List.of(ticket), service.list(OWNER));
        service.petOptions(OWNER);
        verify(tickets, never()).findAllByOrderByIdDesc();
        verify(pets).findAllByOwnerIdOrderByNameAscIdAsc(OWNER.id());
    }

    @Test
    void 客服列表包含所有三个状态() {
        List<Ticket> all = List.of(ticket(TicketStatus.PENDING), ticket(TicketStatus.IN_PROGRESS),
                ticket(TicketStatus.CLOSED));
        when(tickets.findAllByOrderByIdDesc()).thenReturn(all);

        assertEquals(all, service.list(STAFF));
    }

    @Test
    void 主人与客服可以回看已结束工单和原有留言() {
        Ticket ticket = stubVisible(TicketStatus.CLOSED);
        TicketMessage message = new TicketMessage(TICKET_ID, STAFF.id(), MessageKind.REPLY, "已回复",
                LocalDateTime.of(2026, 12, 11, 9, 30));
        when(pets.findNameById(PET_ID)).thenReturn(Optional.of("团团"));
        when(messages.findAllByTicketIdOrderByCreatedAtAscIdAsc(TICKET_ID)).thenReturn(List.of(message));

        for (CurrentAccount viewer : List.of(OWNER, STAFF)) {
            TicketService.Detail detail = service.view(viewer, TICKET_ID);
            assertSame(ticket, detail.ticket());
            assertEquals("团团", detail.petName());
            assertEquals(List.of(message), detail.messages());
            assertNull(detail.archive());
        }
        verifyNoInteractions(archives);
    }

    @Test
    void 他人工单或不存在的工单不返回内容() {
        stubVisible(TicketStatus.PENDING);
        rejected(NOT_FOUND, () -> service.view(OTHER_OWNER, TICKET_ID));
        rejected(NOT_FOUND, () -> service.view(OWNER, 99L));
        verifyNoInteractions(messages, pets, archives);
    }

    @Test
    void 管理员不能访问且双方不能交叉执行操作() {
        assertThrows(AccessDeniedException.class, () -> service.list(ADMIN));
        assertThrows(AccessDeniedException.class, () -> service.view(ADMIN, TICKET_ID));
        assertThrows(AccessDeniedException.class, () -> service.reply(ADMIN, TICKET_ID, "答复", true));
        assertThrows(AccessDeniedException.class, () -> service.create(STAFF, PET_ID, "症状"));
        assertThrows(AccessDeniedException.class, () -> service.withdraw(STAFF, TICKET_ID));
        assertThrows(AccessDeniedException.class, () -> service.supplement(STAFF, TICKET_ID, "补充"));
        assertThrows(AccessDeniedException.class, () -> service.reply(OWNER, TICKET_ID, "答复", true));
        assertThrows(AccessDeniedException.class, () -> service.close(OWNER, TICKET_ID));
        verifyNoInteractions(tickets, messages, pets, archives);
    }

    @Test
    void 撤回取消待受理工单() {
        Ticket ticket = stubLocked(TicketStatus.PENDING);
        service.withdraw(OWNER, TICKET_ID);
        verify(tickets).delete(ticket);
        assertEquals(TicketStatus.PENDING, ticket.getStatus());
        verifyNoInteractions(messages);
    }

    @ParameterizedTest
    @EnumSource(value = TicketStatus.class, names = {"IN_PROGRESS", "CLOSED"})
    void 非待受理工单不能撤回(TicketStatus status) {
        Ticket ticket = stubLocked(status);
        rejected(INVALID_STATE, () -> service.withdraw(OWNER, TICKET_ID));
        verify(tickets, never()).delete(ticket);
        assertEquals(status, ticket.getStatus());
    }

    @Test
    void 其他主人不能撤回或补充工单() {
        Ticket ticket = stubLocked(TicketStatus.PENDING);
        rejected(NOT_FOUND, () -> service.withdraw(OTHER_OWNER, TICKET_ID));
        rejected(NOT_FOUND, () -> service.supplement(OTHER_OWNER, TICKET_ID, "补充"));
        verify(tickets, never()).delete(ticket);
        verifyNoInteractions(messages);
    }

    @Test
    void 处理中允许多次补充且保留状态() {
        Ticket ticket = stubLocked(TicketStatus.IN_PROGRESS);
        service.supplement(OWNER, TICKET_ID, "今天开始进食");
        service.supplement(OWNER, TICKET_ID, "补充一条观察");

        ArgumentCaptor<TicketMessage> saved = ArgumentCaptor.forClass(TicketMessage.class);
        verify(messages, times(2)).save(saved.capture());
        assertMessage(saved.getAllValues().get(0), OWNER, MessageKind.SUPPLEMENT, "今天开始进食");
        assertMessage(saved.getAllValues().get(1), OWNER, MessageKind.SUPPLEMENT, "补充一条观察");
        assertEquals(TicketStatus.IN_PROGRESS, ticket.getStatus());
    }

    @ParameterizedTest
    @EnumSource(value = TicketStatus.class, names = {"PENDING", "CLOSED"})
    void 非处理中的工单不能补充(TicketStatus status) {
        Ticket ticket = stubLocked(status);
        rejected(INVALID_STATE, () -> service.supplement(OWNER, TICKET_ID, "补充"));
        assertEquals(status, ticket.getStatus());
        verifyNoInteractions(messages);
    }

    @Test
    void 补充内容为空时不保存() {
        stubLocked(TicketStatus.IN_PROGRESS);
        rejected(INVALID_INPUT, () -> service.supplement(OWNER, TICKET_ID, " "));
        verifyNoInteractions(messages);
    }

    @ParameterizedTest
    @EnumSource(value = TicketStatus.class, names = {"PENDING", "IN_PROGRESS"})
    void 客服先查档案再保存回复首次进入处理中(TicketStatus initialStatus) {
        Ticket ticket = stubLocked(initialStatus);
        when(archives.findByPetId(PET_ID)).thenReturn(Optional.of(archive()));

        service.reply(STAFF, TICKET_ID, "已阅读记录", true);

        ArgumentCaptor<TicketMessage> saved = ArgumentCaptor.forClass(TicketMessage.class);
        var order = inOrder(archives, messages);
        order.verify(archives).findByPetId(PET_ID);
        order.verify(messages).save(saved.capture());
        assertMessage(saved.getValue(), STAFF, MessageKind.REPLY, "已阅读记录");
        assertEquals(TicketStatus.IN_PROGRESS, ticket.getStatus());
    }

    @Test
    void 已结束空白回复或尚未展示档案时拒绝保存() {
        Ticket ticket = stubLocked(TicketStatus.CLOSED);
        rejected(INVALID_STATE, () -> service.reply(STAFF, TICKET_ID, "答复", true));
        assertEquals(TicketStatus.CLOSED, ticket.getStatus());

        Ticket pending = stubLocked(TicketStatus.PENDING);
        rejected(INVALID_INPUT, () -> service.reply(STAFF, TICKET_ID, "", true));
        rejected(ARCHIVE_UNAVAILABLE, () -> service.reply(STAFF, TICKET_ID, "直接提交", false));
        assertEquals(TicketStatus.PENDING, pending.getStatus());
        verifyNoInteractions(messages, archives);
    }

    @Test
    void 当前查不到档案或档案模块未就绪时回复不会保存() {
        Ticket ticket = stubLocked(TicketStatus.PENDING);
        when(archives.findByPetId(PET_ID)).thenReturn(Optional.empty())
                .thenThrow(new ModuleNotReadyException("档案模块"));

        rejected(ARCHIVE_UNAVAILABLE, () -> service.reply(STAFF, TICKET_ID, "答复", true));
        rejected(ARCHIVE_UNAVAILABLE, () -> service.reply(STAFF, TICKET_ID, "答复", true));
        assertEquals(TicketStatus.PENDING, ticket.getStatus());
        verifyNoInteractions(messages);
    }

    @Test
    void 缺少关联宠物时回复不会保存() {
        Ticket ticket = stubLocked(TicketStatus.PENDING);
        ReflectionTestUtils.setField(ticket, "petId", null);

        rejected(ARCHIVE_UNAVAILABLE, () -> service.reply(STAFF, TICKET_ID, "答复", true));
        assertEquals(TicketStatus.PENDING, ticket.getStatus());
        verifyNoInteractions(messages, archives);
    }

    @Test
    void 档案没有健康记录时客服仍能查阅且不写入档案() {
        stubVisible(TicketStatus.IN_PROGRESS);
        PetArchiveView archive = archive();
        when(archives.findByPetId(PET_ID)).thenReturn(Optional.of(archive));

        TicketService.Detail detail = service.view(STAFF, TICKET_ID);

        assertSame(archive, detail.archive());
        assertEquals(List.of(), detail.archive().records());
        verify(archives).findByPetId(PET_ID);
        verifyNoInteractions(pets);
        verify(messages, never()).save(any());
    }

    @Test
    void 主人打开处理中工单不会触发客服的档案查阅() {
        stubVisible(TicketStatus.IN_PROGRESS);
        assertNull(service.view(OWNER, TICKET_ID).archive());
        verifyNoInteractions(archives);
    }

    @Test
    void 客服可以结束处理中的工单并保留留言() {
        Ticket ticket = stubLocked(TicketStatus.IN_PROGRESS);
        service.close(STAFF, TICKET_ID);
        assertEquals(TicketStatus.CLOSED, ticket.getStatus());
        verifyNoInteractions(messages, archives);
    }

    @ParameterizedTest
    @EnumSource(value = TicketStatus.class, names = {"PENDING", "CLOSED"})
    void 待受理和已结束工单不能执行结束(TicketStatus status) {
        Ticket ticket = stubLocked(status);
        rejected(INVALID_STATE, () -> service.close(STAFF, TICKET_ID));
        assertEquals(status, ticket.getStatus());
        verifyNoInteractions(messages, archives);
    }

    private Ticket stubVisible(TicketStatus status) {
        Ticket ticket = ticket(status);
        when(tickets.findById(TICKET_ID)).thenReturn(Optional.of(ticket));
        return ticket;
    }

    private Ticket stubLocked(TicketStatus status) {
        Ticket ticket = ticket(status);
        when(tickets.findByIdForUpdate(TICKET_ID)).thenReturn(Optional.of(ticket));
        return ticket;
    }

    private static Ticket ticket(TicketStatus status) {
        Ticket ticket = new Ticket(PET_ID, OWNER.id(), "食欲下降");
        ReflectionTestUtils.setField(ticket, "id", TICKET_ID);
        ReflectionTestUtils.setField(ticket, "status", status);
        return ticket;
    }

    private static PetArchiveView archive() {
        return new PetArchiveView(PET_ID, OWNER.id(), "团团", "猫", null, null, null, null, List.of());
    }

    private static void assertMessage(TicketMessage message, CurrentAccount author, MessageKind kind, String content) {
        assertEquals(TICKET_ID, message.getTicketId());
        assertEquals(author.id(), message.getAuthorId());
        assertEquals(kind, message.getKind());
        assertEquals(content, message.getContent());
        assertNotNull(message.getCreatedAt());
    }

    private static void rejected(TicketRejectedException.Reason reason, Executable operation) {
        assertEquals(reason, assertThrows(TicketRejectedException.class, operation).reason());
    }
}
