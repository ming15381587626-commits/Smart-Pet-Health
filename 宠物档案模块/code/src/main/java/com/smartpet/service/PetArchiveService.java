package com.smartpet.service;

import com.smartpet.domain.HealthRecord;
import com.smartpet.domain.Pet;
import com.smartpet.repository.HealthRecordRepository;
import com.smartpet.repository.PetRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 档案控制：新建档案、查看我的档案、登记健康记录、按宠物查阅档案。
 * 主人编号一律由调用方从 CurrentUser.find() 取得后传入，不接受页面表单传入的主人编号。
 * 校验规则集中在本类；校验失败返回明确提示，不抛系统异常。
 */
@Service
public class PetArchiveService {

    /** 本期限定的四类健康记录，与 schema.sql 的 CHECK 约束一致。 */
    public static final Set<String> RECORD_TYPES =
            Set.of("疫苗接种", "驱虫", "就诊", "体重");

    private final PetRepository petRepository;
    private final HealthRecordRepository healthRecordRepository;

    public PetArchiveService(PetRepository petRepository,
                             HealthRecordRepository healthRecordRepository) {
        this.petRepository = petRepository;
        this.healthRecordRepository = healthRecordRepository;
    }

    /** UC03 新建宠物档案。名称为空时不保存。返回保存后的档案编号。 */
    public Long createArchive(Long ownerId, String name, String species, String breed,
                              String gender, LocalDate birthDate, String remark) {
        if (ownerId == null) {
            throw new IllegalArgumentException("请先登录");
        }
        if (isBlank(name)) {
            throw new IllegalArgumentException("宠物名称不能为空");
        }
        Pet pet = new Pet(ownerId, name.trim(), blankToNull(species), blankToNull(breed),
                blankToNull(gender), birthDate, blankToNull(remark));
        return petRepository.save(pet).getId();
    }

    /** UC04 查看我的档案：只返回当前主人名下的档案。 */
    public List<Pet> listMyArchives(Long ownerId) {
        if (ownerId == null) {
            return List.of();
        }
        return petRepository.findByOwnerIdOrderByIdAsc(ownerId);
    }

    /**
     * UC04 查看档案详情：档案不属于当前主人时返回空，界面据此不展示。
     * 没有健康记录时仍返回档案，记录列表为空。
     */
    public Optional<PetArchiveView> getMyArchive(Long ownerId, Long petId) {
        if (ownerId == null || petId == null) {
            return Optional.empty();
        }
        return petRepository.findById(petId)
                .filter(pet -> pet.belongsTo(ownerId))
                .map(this::toView);
    }

    /**
     * UC05 登记健康记录：确认档案属于该主人后新增一条，已有记录保留。
     * 未选档案、档案不属于该主人、日期为空、内容为空、类型不是四类之一，均拒绝保存。
     */
    public Long addHealthRecord(Long ownerId, Long petId, String type,
                                LocalDate occurredOn, String content) {
        if (petId == null) {
            throw new IllegalArgumentException("未选定宠物档案");
        }
        if (ownerId == null) {
            throw new IllegalArgumentException("请先登录");
        }
        Pet pet = petRepository.findById(petId)
                .orElseThrow(() -> new IllegalArgumentException("未选定宠物档案"));
        if (!pet.belongsTo(ownerId)) {
            throw new IllegalArgumentException("该档案不属于当前主人");
        }
        if (type == null || !RECORD_TYPES.contains(type)) {
            throw new IllegalArgumentException("记录类型必须是疫苗接种、驱虫、就诊或体重");
        }
        if (occurredOn == null) {
            throw new IllegalArgumentException("发生日期不能为空");
        }
        if (isBlank(content)) {
            throw new IllegalArgumentException("记录内容不能为空");
        }
        HealthRecord record = new HealthRecord(petId, type, occurredOn, content.trim());
        return healthRecordRepository.save(record).getId();
    }

    /** 实体 → 只读视图，记录按发生日期升序。供本类与只读查询对象共用。 */
    PetArchiveView toView(Pet pet) {
        List<HealthRecordView> records = healthRecordRepository
                .findByPetIdOrderByOccurredOnAsc(pet.getId())
                .stream()
                .map(r -> new HealthRecordView(r.getType(), r.getOccurredOn(), r.getContent()))
                .toList();
        return new PetArchiveView(pet.getId(), pet.getOwnerId(), pet.getName(), pet.getSpecies(),
                pet.getBreed(), pet.getGender(), pet.getBirthDate(), pet.getRemark(), records);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }
}
