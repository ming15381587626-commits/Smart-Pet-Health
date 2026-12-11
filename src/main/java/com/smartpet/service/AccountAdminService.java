package com.smartpet.service;

import com.smartpet.domain.Role;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * 账号控制中由账号模块实现的操作。登录不在这里。
 * 实现时不要修改档案和工单，也不要改 {@link AccountService}。
 */
@Service
public class AccountAdminService {

    /** 只接受主人和客服。登录名或密码为空、登录名重复时不保存。新账号为启用。 */
    public void register(String username, String rawPassword, String name, Role role) {
        throw new ModuleNotReadyException("账号模块");
    }

    /** 返回主人、客服和管理员及其启用状态。 */
    public List<AccountSummary> listAccounts() {
        throw new ModuleNotReadyException("账号模块");
    }

    /**
     * 启用或停用主人、客服账号。
     * 目标是当前管理员自己时必须拒绝，并保持启用。
     */
    public void setEnabled(Long accountId, boolean enabled) {
        throw new ModuleNotReadyException("账号模块");
    }

    /** 建立管理员。登录名或密码为空、登录名重复时不建立。 */
    public void createAdmin(String username, String rawPassword, String name) {
        throw new ModuleNotReadyException("账号模块");
    }
}
