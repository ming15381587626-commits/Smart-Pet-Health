package com.smartpet.web.ticket;

import com.smartpet.domain.Role;
import com.smartpet.security.CurrentAccount;
import com.smartpet.security.CurrentUser;
import com.smartpet.service.TicketRejectedException;
import com.smartpet.service.TicketService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.ModelAndView;

@Controller
@RequestMapping("/tickets")
public class TicketController {
    private static final String ARCHIVE_DISPLAYED_PREFIX = TicketController.class.getName() + ".archiveDisplayed.";

    private final CurrentUser currentUser;
    private final TicketService tickets;

    public TicketController(CurrentUser currentUser, TicketService tickets) {
        this.currentUser = currentUser;
        this.tickets = tickets;
    }

    @GetMapping
    public String list(Model model) {
        CurrentAccount viewer = account();
        model.addAttribute("owner", viewer.role() == Role.OWNER);
        model.addAttribute("tickets", tickets.list(viewer));
        if (viewer.role() == Role.OWNER) {
            model.addAttribute("pets", tickets.petOptions(viewer));
        }
        return "ticket/list";
    }

    @PostMapping
    public String create(@RequestParam(name = "petId", required = false) Long petId,
                         @RequestParam(name = "symptom", required = false) String symptom) {
        return detailRedirect(tickets.create(account(), petId, symptom));
    }

    @GetMapping("/{id}")
    public String view(@PathVariable Long id, HttpServletRequest request, Model model) {
        CurrentAccount viewer = account();
        TicketService.Detail detail = tickets.view(viewer, id);
        if (viewer.role() == Role.STAFF) {
            if (detail.archive() != null) {
                request.getSession().setAttribute(ARCHIVE_DISPLAYED_PREFIX + id, viewer.id());
            } else {
                clearArchiveDisplay(request, id);
            }
        }
        model.addAttribute("owner", viewer.role() == Role.OWNER);
        model.addAttribute("detail", detail);
        return "ticket/detail";
    }

    @PostMapping("/{id}/withdraw")
    public String withdraw(@PathVariable Long id) {
        tickets.withdraw(account(), id);
        return "redirect:/tickets";
    }

    @PostMapping("/{id}/supplement")
    public String supplement(@PathVariable Long id, @RequestParam(name = "content", required = false) String content) {
        tickets.supplement(account(), id, content);
        return detailRedirect(id);
    }

    @PostMapping("/{id}/reply")
    public String reply(@PathVariable Long id, @RequestParam(name = "content", required = false) String content,
                        HttpServletRequest request) {
        CurrentAccount viewer = account();
        HttpSession session = request.getSession(false);
        boolean archiveDisplayed = session != null
                && viewer.id().equals(session.getAttribute(ARCHIVE_DISPLAYED_PREFIX + id));
        tickets.reply(viewer, id, content, archiveDisplayed);
        clearArchiveDisplay(request, id);
        return detailRedirect(id);
    }

    @PostMapping("/{id}/close")
    public String close(@PathVariable Long id, HttpServletRequest request) {
        tickets.close(account(), id);
        clearArchiveDisplay(request, id);
        return detailRedirect(id);
    }

    @ExceptionHandler(TicketRejectedException.class)
    public ModelAndView rejected(TicketRejectedException exception) {
        HttpStatus status = switch (exception.reason()) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case INVALID_INPUT -> HttpStatus.BAD_REQUEST;
            case INVALID_STATE, ARCHIVE_UNAVAILABLE -> HttpStatus.CONFLICT;
        };
        ModelAndView view = new ModelAndView("ticket/error");
        view.setStatus(status);
        view.addObject("message", exception.getMessage());
        return view;
    }

    private CurrentAccount account() {
        return currentUser.find().orElseThrow(() -> new AccessDeniedException("请先登录。"));
    }

    private static String detailRedirect(Long id) {
        return "redirect:/tickets/" + id;
    }

    private static void clearArchiveDisplay(HttpServletRequest request, Long id) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.removeAttribute(ARCHIVE_DISPLAYED_PREFIX + id);
        }
    }
}
