package com.smartpet.service;

/** 登录被拒绝。不修改档案、工单或账号。 */
public class LoginRejectedException extends RuntimeException {

    public LoginRejectedException(String message) {
        super(message);
    }
}
