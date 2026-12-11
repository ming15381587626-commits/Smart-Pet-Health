package com.smartpet.domain;

/** 账号角色。数据库存中文，代码用枚举名。 */
public enum Role {
    OWNER("主人"),
    STAFF("客服"),
    ADMIN("管理员");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static Role fromLabel(String label) {
        for (Role role : values()) {
            if (role.label.equals(label)) {
                return role;
            }
        }
        throw new IllegalArgumentException("未知角色: " + label);
    }
}
