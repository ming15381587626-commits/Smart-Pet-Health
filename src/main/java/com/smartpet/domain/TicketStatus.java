package com.smartpet.domain;

public enum TicketStatus {
    PENDING("待受理"),
    IN_PROGRESS("处理中"),
    CLOSED("已结束");

    private final String label;

    TicketStatus(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static TicketStatus fromLabel(String label) {
        for (TicketStatus status : values()) {
            if (status.label.equals(label)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知工单状态: " + label);
    }
}
