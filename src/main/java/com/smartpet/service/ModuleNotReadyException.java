package com.smartpet.service;

/** 方法签名已定，实现由对应业务模块填写。 */
public class ModuleNotReadyException extends RuntimeException {

    public ModuleNotReadyException(String module) {
        super(module + "尚未实现");
    }
}
