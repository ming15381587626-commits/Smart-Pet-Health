package com.smartpet.repository;

import com.smartpet.domain.Pet;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/** 供问诊选择宠物及校验归属，只读取宠物编号和名称。 */
public interface TicketPetRepository extends Repository<Pet, Long> {
    interface Option {
        Long getId();

        String getName();
    }

    List<Option> findAllByOwnerIdOrderByNameAscIdAsc(Long ownerId);

    boolean existsByIdAndOwnerId(Long id, Long ownerId);

    @Query("select pet.name from Pet pet where pet.id = :id")
    Optional<String> findNameById(@Param("id") Long id);
}
