package com.smartpet.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

/**
 * 宠物档案实体。字段与 db/schema.sql 的「宠物档案」表一一对应，字段已冻结。
 * 一只宠物只属于一名主人；档案下可以没有健康记录。
 */
@Entity
@Table(name = "宠物档案")
public class Pet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "编号")
    private Long id;

    @Column(name = "主人编号", nullable = false)
    private Long ownerId;

    @Column(name = "名称", nullable = false, length = 64)
    private String name;

    @Column(name = "物种", length = 8)
    private String species;

    @Column(name = "品种", length = 64)
    private String breed;

    @Column(name = "性别", length = 8)
    private String gender;

    @Column(name = "出生日期")
    private LocalDate birthDate;

    @Column(name = "备注", length = 255)
    private String remark;

    protected Pet() { }

    public Pet(Long ownerId, String name, String species, String breed,
               String gender, LocalDate birthDate, String remark) {
        this.ownerId = ownerId;
        this.name = name;
        this.species = species;
        this.breed = breed;
        this.gender = gender;
        this.birthDate = birthDate;
        this.remark = remark;
    }

    /** 归属判断：档案主人编号与当前账号一致才允许查看与登记。 */
    public boolean belongsTo(Long ownerId) {
        return this.ownerId != null && this.ownerId.equals(ownerId);
    }

    public Long getId() { return id; }
    public Long getOwnerId() { return ownerId; }
    public String getName() { return name; }
    public String getSpecies() { return species; }
    public String getBreed() { return breed; }
    public String getGender() { return gender; }
    public LocalDate getBirthDate() { return birthDate; }
    public String getRemark() { return remark; }
}
