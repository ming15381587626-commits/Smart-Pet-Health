package com.smartpet.service;

import static com.smartpet.service.TicketRejectedException.Reason.ARCHIVE_UNAVAILABLE;
import static com.smartpet.service.TicketRejectedException.Reason.INVALID_INPUT;
import static com.smartpet.service.TicketRejectedException.Reason.INVALID_STATE;
import static com.smartpet.service.TicketRejectedException.Reason.NOT_FOUND;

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
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketService {
    private static final int MAX_TEXT_LENGTH = 500;

    private final TicketRepository tickets;
    private final TicketMessageRepository messages;
    private final TicketPetRepository pets;
    private final PetArchiveQuery archiveQuery;

    public TicketService(TicketRepository tickets, TicketMessageRepository messages,
                         TicketPetRepository pets, PetArchiveQuery archiveQuery) {
        this.tickets = tickets;
        this.messages = messages;
        this.pets = pets;
        this.archiveQuery = archiveQuery;
    }

    @Transactional(readOnly = true)
    public List<Ticket> list(CurrentAccount viewer) {
        return switch (viewer.role()) {
            case OWNER -> tickets.findAllByOwnerIdOrderByIdDesc(viewer.id());
            case STAFF -> tickets.findAllByOrderByIdDesc();
            case ADMIN -> throw new AccessDeniedException("管理员不能查看工单。");
        };
    }

    @Transactional(readOnly = true)
    public List<TicketPetRepository.Option> petOptions(CurrentAccount owner) {
        requireRole(owner, Role.OWNER);
        return pets.findAllByOwnerIdOrderByNameAscIdAsc(owner.id());
    }

    @Transactional
    public Long create(CurrentAccount owner, Long petId, String symptom) {
        requireRole(owner, Role.OWNER);
        if (petId == null) {
            throw new TicketRejectedException(INVALID_INPUT, "请选择要问诊的宠物。");
        }
        String description = requiredText(symptom, "症状说明");
        if (!pets.existsByIdAndOwnerId(petId, owner.id())) {
            throw new TicketRejectedException(INVALID_INPUT, "请选择自己名下的宠物。");
        }
        return tickets.save(new Ticket(petId, owner.id(), description)).getId();
    }

    @Transactional(readOnly = true)
    public Detail view(CurrentAccount viewer, Long id) {
        if (viewer.role() == Role.ADMIN) {
            throw new AccessDeniedException("管理员不能查看工单。");
        }
        Ticket ticket = tickets.findById(id).orElseThrow(TicketService::notFound);
        if (viewer.role() == Role.OWNER) {
            requireOwner(ticket, viewer);
        }
        Long petId = ticket.getPetId();
        Optional<PetArchiveView> archive = viewer.role() == Role.STAFF && ticket.getStatus() != TicketStatus.CLOSED
                ? readArchive(petId) : Optional.empty();
        String petName = archive.map(PetArchiveView::name)
                .orElseGet(() -> petId == null ? null : pets.findNameById(petId).orElse(null));
        return new Detail(ticket, petName, messages.findAllByTicketIdOrderByCreatedAtAscIdAsc(id),
                archive.orElse(null));
    }

    @Transactional
    public void withdraw(CurrentAccount owner, Long id) {
        requireRole(owner, Role.OWNER);
        Ticket ticket = lockedTicket(id);
        requireOwner(ticket, owner);
        if (ticket.getStatus() != TicketStatus.PENDING) {
            throw new TicketRejectedException(INVALID_STATE, "只有待受理的工单可以撤回。");
        }
        tickets.delete(ticket);
    }

    @Transactional
    public void supplement(CurrentAccount owner, Long id, String content) {
        requireRole(owner, Role.OWNER);
        Ticket ticket = lockedTicket(id);
        requireOwner(ticket, owner);
        if (ticket.getStatus() != TicketStatus.IN_PROGRESS) {
            throw new TicketRejectedException(INVALID_STATE, "只有处理中的工单可以补充说明。");
        }
        addMessage(ticket, owner, MessageKind.SUPPLEMENT, requiredText(content, "补充说明"));
    }

    @Transactional
    public void reply(CurrentAccount staff, Long id, String content, boolean archiveDisplayed) {
        requireRole(staff, Role.STAFF);
        Ticket ticket = lockedTicket(id);
        if (ticket.getStatus() == TicketStatus.CLOSED) {
            throw new TicketRejectedException(INVALID_STATE, "已结束的工单不能回复。");
        }
        String reply = requiredText(content, "回复");
        if (!archiveDisplayed || readArchive(ticket.getPetId()).isEmpty()) {
            throw new TicketRejectedException(ARCHIVE_UNAVAILABLE, "请查看工单，并在关联档案成功显示后提交回复。");
        }
        addMessage(ticket, staff, MessageKind.REPLY, reply);
        ticket.recordReply();
    }

    @Transactional
    public void close(CurrentAccount staff, Long id) {
        requireRole(staff, Role.STAFF);
        Ticket ticket = lockedTicket(id);
        if (ticket.getStatus() != TicketStatus.IN_PROGRESS) {
            throw new TicketRejectedException(INVALID_STATE, "只有处理中的工单可以结束。");
        }
        ticket.close();
    }

    private Ticket lockedTicket(Long id) {
        return tickets.findByIdForUpdate(id).orElseThrow(TicketService::notFound);
    }

    private Optional<PetArchiveView> readArchive(Long petId) {
        if (petId == null) {
            return Optional.empty();
        }
        try {
            return archiveQuery.findByPetId(petId);
        } catch (ModuleNotReadyException exception) {
            return Optional.empty();
        }
    }

    private void addMessage(Ticket ticket, CurrentAccount author, MessageKind kind, String content) {
        messages.save(new TicketMessage(ticket.getId(), author.id(), kind, content, LocalDateTime.now()));
    }

    private static void requireRole(CurrentAccount user, Role role) {
        if (user.role() != role) {
            throw new AccessDeniedException("当前角色不能执行此操作。");
        }
    }

    private static void requireOwner(Ticket ticket, CurrentAccount owner) {
        if (!owner.id().equals(ticket.getOwnerId())) {
            throw notFound();
        }
    }

    private static TicketRejectedException notFound() {
        return new TicketRejectedException(NOT_FOUND, "找不到该问诊工单。");
    }

    private static String requiredText(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new TicketRejectedException(INVALID_INPUT, label + "不能为空。");
        }
        String text = value.strip();
        if (text.codePointCount(0, text.length()) > MAX_TEXT_LENGTH) {
            throw new TicketRejectedException(INVALID_INPUT, label + "不能超过 " + MAX_TEXT_LENGTH + " 个字符。");
        }
        return text;
    }

    public record Detail(Ticket ticket, String petName, List<TicketMessage> messages, PetArchiveView archive) {
    }
}
