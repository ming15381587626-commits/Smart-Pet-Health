-- 预置第一名管理员。登录名 admin，初始口令 admin123。不能通过注册得到。
-- 密码列为 BCrypt 哈希。重复执行不会再插入同名账号。

INSERT INTO `账号` (`登录名`, `密码`, `姓名`, `角色`, `是否启用`)
SELECT 'admin', '$2a$10$QPPEJkymZHIs1P/c2CbxfOpCGjhQl5OymzjZnw3m8.2nvkc3PzMN.', '系统管理员', '管理员', 1
WHERE NOT EXISTS (SELECT 1 FROM `账号` WHERE `登录名` = 'admin');
