package com.smartpet.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

/**
 * 健康记录实体。字段与 db/schema.sql 的「健康记录」表一一对应，字段已冻结。
 * 记录只追加，不修改、不覆盖已有记录。
 */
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
    private String type;

    @Column(name = "发生日期", nullable = false)
    private LocalDate occurredOn;

    @Column(name = "内容", nullable = false, length = 500)
    private String content;

    protected HealthRecord() { }

    public HealthRecord(Long petId, String type, LocalDate occurredOn, String content) {
        this.petId = petId;
        this.type = type;
        this.occurredOn = occurredOn;
        this.content = content;
    }

    public Long getId() { return id; }
    public Long getPetId() { return petId; }
    public String getType() { return type; }
    public LocalDate getOccurredOn() { return occurredOn; }
    public String getContent() { return content; }
}
