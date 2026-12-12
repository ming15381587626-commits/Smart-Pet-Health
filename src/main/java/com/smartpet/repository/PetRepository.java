package com.smartpet.repository;

import com.smartpet.domain.Pet;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/** 宠物档案的数据访问。表结构由 db/schema.sql 定义，这里不新增字段。 */
public interface PetRepository extends JpaRepository<Pet, Long> {

    /** 查看我的档案：按主人编号列出。 */
    List<Pet> findByOwnerIdOrderByIdAsc(Long ownerId);

    /** 删除账号前确认该主人名下是否还有档案。 */
    boolean existsByOwnerId(Long ownerId);
}
