package com.smartpet.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 账号。密码字段保存 BCrypt 哈希。 */
@Entity
@Table(name = "账号")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "编号")
    private Long id;

    @Column(name = "登录名", nullable = false, unique = true, length = 64)
    private String username;

    @Column(name = "密码", nullable = false, length = 100)
    private String password;

    @Column(name = "姓名", nullable = false, length = 64)
    private String name;

    @Column(name = "角色", nullable = false, length = 16)
    private Role role;

    @Column(name = "是否启用", nullable = false)
    private boolean enabled;

    protected Account() {
    }

    public Account(Long id, String username, String password, String name, Role role, boolean enabled) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.name = name;
        this.role = role;
        this.enabled = enabled;
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public String getName() {
        return name;
    }

    public Role getRole() {
        return role;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
