package com.smartpet.web.pet;

import com.smartpet.domain.Pet;
import com.smartpet.security.CurrentAccount;
import com.smartpet.security.CurrentUser;
import com.smartpet.service.PetArchiveService;
import com.smartpet.service.PetArchiveView;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 宠物档案界面：新建档案、查看我的档案、登记健康记录。
 * 路径统一使用 /pets；主人编号只从登录身份读取，不接收表单传入的 ownerId。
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

    /** 未登录统一回登录页；角色必须是主人。 */
    private CurrentAccount requireOwner() {
        return currentUser.find()
                .filter(a -> "OWNER".equals(a.role().name()))
                .orElseThrow(() -> new IllegalStateException("需要以宠物主人身份登录"));
    }

    /** GET /pets 我的档案列表。 */
    @GetMapping
    public String list(Model model) {
        CurrentAccount account = requireOwner();
        model.addAttribute("pets", service.listMyArchives(account.id()));
        return "pet/list";
    }

    /** GET /pets/new 新建档案表单。 */
    @GetMapping("/new")
    public String newForm(Model model) {
        requireOwner();
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new PetForm());
        }
        return "pet/form";
    }

    /** POST /pets 提交新建档案。名称为空时不保存，带错误信息回到表单。 */
    @PostMapping
    public String create(@ModelAttribute("form") PetForm form,
                         RedirectAttributes ra) {
        CurrentAccount account = requireOwner();
        try {
            Long id = service.createArchive(
                    account.id(), form.name(), form.species(), form.breed(),
                    form.gender(), parseDate(form.birthDate()), form.remark());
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
        CurrentAccount account = requireOwner();
        Optional<PetArchiveView> view = service.getMyArchive(account.id(), id);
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
        CurrentAccount account = requireOwner();
        try {
            service.addHealthRecord(account.id(), id, form.type(),
                    parseDate(form.occurredOn()), form.content());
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

    /** 新建档案表单（可空字段允许为空）。 */
    public static class PetForm {
        private String name;
        private String species;
        private String breed;
        private String gender;
        private String birthDate;
        private String remark;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getSpecies() { return species; }
        public void setSpecies(String species) { this.species = species; }
        public String getBreed() { return breed; }
        public void setBreed(String breed) { this.breed = breed; }
        public String getGender() { return gender; }
        public void setGender(String gender) { this.gender = gender; }
        public String getBirthDate() { return birthDate; }
        public void setBirthDate(String birthDate) { this.birthDate = birthDate; }
        public String getRemark() { return remark; }
        public void setRemark(String remark) { this.remark = remark; }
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
