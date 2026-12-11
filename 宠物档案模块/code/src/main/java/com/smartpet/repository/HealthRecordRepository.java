package com.smartpet.repository;

import com.smartpet.domain.HealthRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** 健康记录的数据访问。记录只追加，本接口不提供删除与覆盖更新业务。 */
public interface HealthRecordRepository extends JpaRepository<HealthRecord, Long> {

    /** 按宠物编号查阅，并按发生日期升序排列。 */
    List<HealthRecord> findByPetIdOrderByOccurredOnAsc(Long petId);
}
