package com.smartpet.service;

import com.smartpet.domain.Role;

public record AccountSummary(Long id, String username, String name, Role role, boolean enabled) {
}
