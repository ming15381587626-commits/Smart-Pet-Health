package com.smartpet.service;

public class BadCredentialsLoginException extends LoginRejectedException {

    public BadCredentialsLoginException() {
        super("账号或密码不正确");
    }
}
