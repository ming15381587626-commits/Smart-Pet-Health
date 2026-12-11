package com.smartpet.domain;

public enum RecordType {
    VACCINE("疫苗接种"),
    DEWORM("驱虫"),
    VISIT("就诊"),
    WEIGHT("体重");

    private final String label;

    RecordType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static RecordType fromLabel(String label) {
        for (RecordType type : values()) {
            if (type.label.equals(label)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知健康记录类型: " + label);
    }
}
