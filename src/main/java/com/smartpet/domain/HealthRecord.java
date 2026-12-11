package com.smartpet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

/** 健康记录。只追加，不覆盖已有记录。 */
@Entity
@Table(name = "健康记录")
public class HealthRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "编号")
    private Long id;

    @Column(name = "宠物编号", nullable = false)
    private Long petId;

    @Column(name = "类型", nullable = false, length = 16)
    private RecordType type;

    @Column(name = "发生日期", nullable = false)
    private LocalDate occurredOn;

    @Column(name = "内容", nullable = false, length = 500)
    private String content;

    protected HealthRecord() {
    }

    public Long getId() {
        return id;
    }

    public Long getPetId() {
        return petId;
    }

    public RecordType getType() {
        return type;
    }

    public LocalDate getOccurredOn() {
        return occurredOn;
    }

    public String getContent() {
        return content;
    }
}
