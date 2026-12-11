package com.smartpet.repository;

import com.smartpet.domain.Pet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** 宠物档案的数据访问。不新增业务字段，不改表结构。 */
public interface PetRepository extends JpaRepository<Pet, Long> {

    /** 查看我的档案：按主人编号列出。 */
    List<Pet> findByOwnerIdOrderByIdAsc(Long ownerId);
}
