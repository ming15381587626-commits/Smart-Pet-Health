package com.smartpet.web.pet;

import com.smartpet.domain.RecordType;
import com.smartpet.domain.Role;
import com.smartpet.domain.Species;
import com.smartpet.security.CurrentAccount;
import com.smartpet.security.CurrentUser;
import com.smartpet.service.PetArchiveService;
import com.smartpet.service.PetArchiveView;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * 宠物档案界面：新建档案、查看我的档案、登记健康记录。
 * 路径统一使用 /pets；主人编号只从登录身份读取，不接收表单传入的主人编号。
 * SecurityConfig 已限制 /pets/** 只有 OWNER 可访问，这里再取一次身份得到编号。
 */
@Controller
@RequestMapping("/pets")
public class PetArchiveController {

    private final PetArchiveService service;
    private final CurrentUser currentUser;

    public PetArchiveController(PetArchiveService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    /** 当前主人编号：未登录或角色不符时抛错，由 Spring Security 拦截，正常流程不会走到这里。 */
    private Long requireOwnerId() {
        CurrentAccount account = currentUser.find()
                .filter(a -> a.role() == Role.OWNER)
                .orElseThrow(() -> new IllegalStateException("需要以宠物主人身份登录"));
        return account.id();
    }

    /** GET /pets 我的档案列表。 */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("pets", service.listMyArchives(requireOwnerId()));
        return "pet/list";
    }

    /** GET /pets/new 新建档案表单。 */
    @GetMapping("/new")
    public String newForm(Model model) {
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new PetForm());
        }
        return "pet/form";
    }

    /** POST /pets 提交新建档案。名称为空时不保存，带错误信息回到表单。 */
    @PostMapping
    public String create(@ModelAttribute("form") PetForm form, RedirectAttributes ra) {
        try {
            Long id = service.createArchive(requireOwnerId(), form.getName(),
                    parseSpecies(form.getSpecies()), form.getBreed(), form.getSex(),
                    parseDate(form.getBirthday()), form.getNote());
            ra.addFlashAttribute("message", "建档成功，可继续登记第一条健康记录");
            return "redirect:/pets/" + id;
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("form", form);
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/pets/new";
        }
    }

    /** GET /pets/{id} 档案详情：资料 + 按日期排列的健康记录 + 登记表单。 */
    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        Optional<PetArchiveView> view = service.getMyArchive(requireOwnerId(), id);
        if (view.isEmpty()) {
            return "redirect:/pets"; // 不属于当前主人或不存在：不展示
        }
        model.addAttribute("archive", view.get());
        if (!model.containsAttribute("recordForm")) {
            model.addAttribute("recordForm", new RecordForm());
        }
        return "pet/detail";
    }

    /** POST /pets/{id}/records 提交健康记录；校验失败回到详情页提示。 */
    @PostMapping("/{id}/records")
    public String addRecord(@PathVariable Long id,
                            @ModelAttribute("recordForm") RecordForm form,
                            RedirectAttributes ra) {
        try {
            service.addHealthRecord(requireOwnerId(), id,
                    parseRecordType(form.getType()), parseDate(form.getOccurredOn()), form.getContent());
            ra.addFlashAttribute("message", "健康记录已保存");
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            ra.addFlashAttribute("recordForm", form);
        }
        return "redirect:/pets/" + id;
    }

    private static LocalDate parseDate(String text) {
        return text == null || text.isBlank() ? null : LocalDate.parse(text.trim());
    }

    /** 物种下拉框为空时保存为 null（表允许 NULL）；非法值由枚举转换抛错并提示。 */
    private static Species parseSpecies(String label) {
        return label == null || label.isBlank() ? null : Species.fromLabel(label.trim());
    }

    /** 类型为空时传 null，由服务层按「类型不是四类之一」拒绝保存。 */
    private static RecordType parseRecordType(String label) {
        return label == null || label.isBlank() ? null : RecordType.fromLabel(label.trim());
    }

    /** 新建档案表单。 */
    public static class PetForm {
        private String name;
        private String species;
        private String breed;
        private String sex;
        private String birthday;
        private String note;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getSpecies() { return species; }
        public void setSpecies(String species) { this.species = species; }
        public String getBreed() { return breed; }
        public void setBreed(String breed) { this.breed = breed; }
        public String getSex() { return sex; }
        public void setSex(String sex) { this.sex = sex; }
        public String getBirthday() { return birthday; }
        public void setBirthday(String birthday) { this.birthday = birthday; }
        public String getNote() { return note; }
        public void setNote(String note) { this.note = note; }
    }

    /** 登记健康记录表单。 */
    public static class RecordForm {
        private String type;
        private String occurredOn;
        private String content;

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public String getOccurredOn() { return occurredOn; }
        public void setOccurredOn(String occurredOn) { this.occurredOn = occurredOn; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
    }
}
