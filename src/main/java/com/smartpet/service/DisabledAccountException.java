package com.smartpet.service;

public class DisabledAccountException extends LoginRejectedException {

    public DisabledAccountException() {
        super("账号已停用");
    }
}
