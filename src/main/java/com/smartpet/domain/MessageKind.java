package com.smartpet.domain;

public enum MessageKind {
    REPLY("回复"),
    SUPPLEMENT("补充");

    private final String label;

    MessageKind(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static MessageKind fromLabel(String label) {
        for (MessageKind kind : values()) {
            if (kind.label.equals(label)) {
                return kind;
            }
        }
        throw new IllegalArgumentException("未知消息种类: " + label);
    }
}
