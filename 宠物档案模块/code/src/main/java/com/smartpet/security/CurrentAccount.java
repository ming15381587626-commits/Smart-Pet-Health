package com.smartpet.security;

/** 当前登录身份（仅演示用，小组工程已有定义，提交时不要复制）。 */
public record CurrentAccount(Long id, String loginName, Role role) {
}
