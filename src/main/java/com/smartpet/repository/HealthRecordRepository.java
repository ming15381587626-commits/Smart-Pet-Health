package com.smartpet.repository;

import com.smartpet.domain.HealthRecord;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** 健康记录的数据访问。记录只追加，不提供删除与覆盖更新的业务方法。 */
public interface HealthRecordRepository extends JpaRepository<HealthRecord, Long> {

    /** 按宠物编号查阅，按发生日期升序排列。 */
    List<HealthRecord> findByPetIdOrderByOccurredOnAsc(Long petId);
}
