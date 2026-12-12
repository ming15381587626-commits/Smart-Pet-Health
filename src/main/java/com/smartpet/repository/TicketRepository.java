package com.smartpet.repository;

import com.smartpet.domain.Ticket;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    List<Ticket> findAllByOwnerIdOrderByIdDesc(Long ownerId);

    /** 删除账号前确认该主人是否还有问诊工单。 */
    boolean existsByOwnerId(Long ownerId);

    List<Ticket> findAllByOrderByIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ticket from Ticket ticket where ticket.id = :id")
    Optional<Ticket> findByIdForUpdate(@Param("id") Long id);
}
