package com.smartpet.service;

import java.time.LocalDate;

/** 健康记录的只读视图，与档案视图一起返回。 */
public record HealthRecordView(
        String type,
        LocalDate occurredOn,
        String content) {
}
