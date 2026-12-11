package com.smartpet.security;

import com.smartpet.service.AccountService;
import com.smartpet.service.DisabledAccountException;
import com.smartpet.service.LoginRejectedException;
import com.smartpet.service.LoginResult;
import java.util.List;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

/** 网页登录走这里，核对规则与 {@link AccountService#login} 相同。 */
@Component
public class AccountAuthenticationProvider implements AuthenticationProvider {

    private final AccountService accountService;

    public AccountAuthenticationProvider(AccountService accountService) {
        this.accountService = accountService;
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        String username = authentication.getName();
        String rawPassword = String.valueOf(authentication.getCredentials());
        try {
            LoginResult result = accountService.login(username, rawPassword);
            LoginPrincipal principal = new LoginPrincipal(result.id(), username, result.role());
            return UsernamePasswordAuthenticationToken.authenticated(
                    principal,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + result.role().name())));
        } catch (DisabledAccountException ex) {
            throw new DisabledException(ex.getMessage(), ex);
        } catch (LoginRejectedException ex) {
            throw new BadCredentialsException(ex.getMessage(), ex);
        }
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
