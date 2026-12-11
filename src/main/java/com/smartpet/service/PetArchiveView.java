package com.smartpet.service;

import java.time.LocalDate;
import java.util.List;

/** 按宠物查阅档案的只读结果。没有健康记录时 records 为空列表，档案本身仍然返回。 */
public record PetArchiveView(
        Long id,
        Long ownerId,
        String name,
        String species,
        String breed,
        String sex,
        LocalDate birthday,
        String note,
        List<HealthRecordView> records) {
}
