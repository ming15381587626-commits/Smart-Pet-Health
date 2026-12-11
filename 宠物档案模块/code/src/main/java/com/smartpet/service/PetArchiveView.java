package com.smartpet.service;

import java.time.LocalDate;
import java.util.List;

/**
 * 档案查阅视图：档案基本资料 + 按发生日期排列的健康记录。
 * 供「查看宠物档案」页面和问诊模块在回复前查阅使用；只读，不提供写方法。
 */
public record PetArchiveView(
        Long id,
        Long ownerId,
        String name,
        String species,
        String breed,
        String gender,
        LocalDate birthDate,
        String remark,
        List<HealthRecordView> records) {

    public PetArchiveView {
        records = records == null ? List.of() : List.copyOf(records);
    }

    /** 没有记录时仍返回档案，列表为空。 */
    public boolean hasNoRecords() {
        return records.isEmpty();
    }
}
