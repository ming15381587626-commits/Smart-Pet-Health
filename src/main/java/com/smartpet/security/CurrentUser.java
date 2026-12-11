package com.smartpet.security;

import java.util.Optional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** 其他模块用这个入口读取当前账号编号和角色。未登录时为空。 */
@Component
public class CurrentUser {

    public Optional<CurrentAccount> find() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof LoginPrincipal principal)) {
            return Optional.empty();
        }
        return Optional.of(new CurrentAccount(principal.id(), principal.role()));
    }
}
