package com.smartpet.service;

import com.smartpet.repository.PetRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * 按宠物编号查阅档案。供问诊回复前调用，由档案模块填写方法体。
 * 查不到宠物时返回空，不要抛业务异常冒充“没找到”。本方法不能修改档案或健康记录。
 */
@Service
public class PetArchiveQuery {

    private final PetRepository petRepository;
    private final PetArchiveService petArchiveService;

    public PetArchiveQuery(PetRepository petRepository, PetArchiveService petArchiveService) {
        this.petRepository = petRepository;
        this.petArchiveService = petArchiveService;
    }

    public Optional<PetArchiveView> findByPetId(Long petId) {
        // ↓↓↓ 档案模块填写的方法体：只读查询，全程无 save/delete ↓↓↓
        if (petId == null) {
            return Optional.empty();
        }
        return petRepository.findById(petId).map(petArchiveService::toView);
        // ↑↑↑ 方法体结束 ↑↑↑
    }
}
