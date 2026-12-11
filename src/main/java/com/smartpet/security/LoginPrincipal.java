package com.smartpet.security;

import com.smartpet.domain.Role;

/** 登录成功后放进安全上下文的身份，供其他模块读取。 */
public record LoginPrincipal(Long id, String username, Role role) {
}
