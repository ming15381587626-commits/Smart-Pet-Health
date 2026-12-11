package com.smartpet.service;

import java.time.LocalDate;

public record HealthRecordView(Long id, String type, LocalDate occurredOn, String content) {
}
