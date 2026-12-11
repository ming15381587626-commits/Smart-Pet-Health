package com.smartpet.service;

import com.smartpet.domain.Role;

/** 登录成功后交给页面和其他模块的身份。 */
public record LoginResult(Long id, Role role) {
}
