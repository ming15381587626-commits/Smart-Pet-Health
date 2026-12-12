package com.smartpet.repository;

import com.smartpet.domain.TicketMessage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TicketMessageRepository extends JpaRepository<TicketMessage, Long> {
    List<TicketMessage> findAllByTicketIdOrderByCreatedAtAscIdAsc(Long ticketId);

    /** 删除账号前确认该账号是否写过工单消息。 */
    boolean existsByAuthorId(Long authorId);
}
