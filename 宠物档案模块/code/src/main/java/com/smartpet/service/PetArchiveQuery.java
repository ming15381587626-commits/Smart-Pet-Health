package com.smartpet.service;

import com.smartpet.domain.Pet;
import com.smartpet.repository.HealthRecordRepository;
import com.smartpet.repository.PetRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * 按宠物查阅档案 —— 只读查询对象，供问诊模块在客服回复前调用。
 *
 * 【团队约定】此类的方法签名由架构模块预先留好，本模块只填写 findByPetId 的方法体，
 * 不改变签名、不新增写入方法。若小组工程已存在本类，请只复制 findByPetId 的方法体
 * 与所需依赖字段，不要新建重复类。
 *
 * 回复问诊在保存回复前必须先调用本方法；返回空 Optional 时不能提交回复。
 * 本方法不修改档案或健康记录。
 */
@Component
public class PetArchiveQuery {

    private final PetRepository petRepository;
    private final HealthRecordRepository healthRecordRepository;

    public PetArchiveQuery(PetRepository petRepository,
                           HealthRecordRepository healthRecordRepository) {
        this.petRepository = petRepository;
        this.healthRecordRepository = healthRecordRepository;
    }

    /**
     * 按档案编号查阅宠物档案与健康记录（只读）。
     *
     * @param petId 档案编号
     * @return 有该宠物时返回档案视图（无记录时列表为空、档案仍返回）；
     *         没有该宠物时返回空 Optional，不抛异常、不视为系统错误
     */
    public Optional<PetArchiveView> findByPetId(Long petId) {
        // ↓↓↓ 本模块填写的方法体：只读查询，全程无 save/delete ↓↓↓
        if (petId == null) {
            return Optional.empty();
        }
        return petRepository.findById(petId).map(this::toReadOnlyView);
        // ↑↑↑ 方法体结束 ↑↑↑
    }

    private PetArchiveView toReadOnlyView(Pet pet) {
        List<HealthRecordView> records = healthRecordRepository
                .findByPetIdOrderByOccurredOnAsc(pet.getId())
                .stream()
                .map(r -> new HealthRecordView(r.getType(), r.getOccurredOn(), r.getContent()))
                .toList();
        return new PetArchiveView(pet.getId(), pet.getOwnerId(), pet.getName(), pet.getSpecies(),
                pet.getBreed(), pet.getGender(), pet.getBirthDate(), pet.getRemark(), records);
    }
}
