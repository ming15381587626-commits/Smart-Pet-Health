package com.smartpet.security;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 当前登录身份读取器（仅演示用，小组工程由架构模块提供，提交时不要复制）。
 * 小组工程中的签名同样是 Optional<CurrentAccount> find()。
 */
@Component
public class CurrentUser {

    private static final String KEY = "currentAccount";

    private final HttpSession session;

    public CurrentUser(HttpSession session) {
        this.session = session;
    }

    /** 未登录时返回空。 */
    public Optional<CurrentAccount> find() {
        return Optional.ofNullable((CurrentAccount) session.getAttribute(KEY));
    }

    public void set(CurrentAccount account) {
        session.setAttribute(KEY, account);
    }

    public void clear() {
        session.removeAttribute(KEY);
    }
}
