package com.smartpet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 问诊工单。状态只有待受理、处理中、已结束。 */
@Entity
@Table(name = "问诊工单")
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "编号")
    private Long id;

    @Column(name = "宠物编号", nullable = false)
    private Long petId;

    @Column(name = "主人编号", nullable = false)
    private Long ownerId;

    @Column(name = "症状说明", nullable = false, length = 500)
    private String symptom;

    @Column(name = "状态", nullable = false, length = 16)
    private TicketStatus status;

    protected Ticket() {
    }

    public Ticket(Long petId, Long ownerId, String symptom) {
        this.petId = petId;
        this.ownerId = ownerId;
        this.symptom = symptom;
        this.status = TicketStatus.PENDING;
    }

    public void recordReply() {
        if (status == TicketStatus.PENDING) {
            status = TicketStatus.IN_PROGRESS;
        }
    }

    public void close() {
        status = TicketStatus.CLOSED;
    }

    public Long getId() {
        return id;
    }

    public Long getPetId() {
        return petId;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getSymptom() {
        return symptom;
    }

    public TicketStatus getStatus() {
        return status;
    }
}
