package com.smartpet.service;

import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * 按宠物编号查阅档案。供问诊回复前调用，由档案模块填写方法体。
 * 查不到宠物时返回空，不要抛业务异常冒充“没找到”。本方法不能修改档案或健康记录。
 */
@Service
public class PetArchiveQuery {

    public Optional<PetArchiveView> findByPetId(Long petId) {
        throw new ModuleNotReadyException("档案模块");
    }
}
