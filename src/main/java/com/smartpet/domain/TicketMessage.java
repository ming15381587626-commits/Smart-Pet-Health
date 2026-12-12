package com.smartpet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** 工单消息。客服回复和主人补充用种类区分。 */
@Entity
@Table(name = "工单消息")
public class TicketMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "编号")
    private Long id;

    @Column(name = "工单编号", nullable = false)
    private Long ticketId;

    @Column(name = "作者编号", nullable = false)
    private Long authorId;

    @Column(name = "种类", nullable = false, length = 8)
    private MessageKind kind;

    @Column(name = "内容", nullable = false, length = 500)
    private String content;

    @Column(name = "时间", nullable = false)
    private LocalDateTime createdAt;

    protected TicketMessage() {
    }

    public TicketMessage(Long ticketId, Long authorId, MessageKind kind, String content, LocalDateTime createdAt) {
        this.ticketId = ticketId;
        this.authorId = authorId;
        this.kind = kind;
        this.content = content;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public Long getTicketId() {
        return ticketId;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public MessageKind getKind() {
        return kind;
    }

    public String getContent() {
        return content;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
