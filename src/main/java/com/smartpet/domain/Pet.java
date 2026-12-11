package com.smartpet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

/** 宠物档案。一只宠物只属于一名主人。 */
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
    private Species species;

    @Column(name = "品种", length = 64)
    private String breed;

    @Column(name = "性别", length = 8)
    private String sex;

    @Column(name = "出生日期")
    private LocalDate birthday;

    @Column(name = "备注", length = 255)
    private String note;

    protected Pet() {
    }

    /** 档案模块新建档案时使用。字段含义与表结构不变。 */
    public Pet(Long ownerId, String name, Species species, String breed,
               String sex, LocalDate birthday, String note) {
        this.ownerId = ownerId;
        this.name = name;
        this.species = species;
        this.breed = breed;
        this.sex = sex;
        this.birthday = birthday;
        this.note = note;
    }

    /** 档案归属判断：主人编号一致才允许查看与登记。 */
    public boolean belongsTo(Long ownerId) {
        return this.ownerId != null && this.ownerId.equals(ownerId);
    }

    public Long getId() {
        return id;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getName() {
        return name;
    }

    public Species getSpecies() {
        return species;
    }

    public String getBreed() {
        return breed;
    }

    public String getSex() {
        return sex;
    }

    public LocalDate getBirthday() {
        return birthday;
    }

    public String getNote() {
        return note;
    }
}
