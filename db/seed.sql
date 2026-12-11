-- 预置第一名管理员。登录名 admin，初始口令 admin123。不能通过注册得到。
-- 密码列为 BCrypt 哈希。重复执行不会再插入同名账号。

INSERT INTO `账号` (`登录名`, `密码`, `姓名`, `角色`, `是否启用`)
SELECT 'admin', '$2a$10$QPPEJkymZHIs1P/c2CbxfOpCGjhQl5OymzjZnw3m8.2nvkc3PzMN.', '系统管理员', '管理员', 1
WHERE NOT EXISTS (SELECT 1 FROM `账号` WHERE `登录名` = 'admin');

-- 网页联调账号。注册和档案页面尚未实现，因此一并预置主人和客服，口令同样是 admin123。
-- 主人名下有一只宠物，才能在问诊页发起工单。重复执行不会再插入同名数据。

INSERT INTO `账号` (`登录名`, `密码`, `姓名`, `角色`, `是否启用`)
SELECT 'owner', '$2a$10$QPPEJkymZHIs1P/c2CbxfOpCGjhQl5OymzjZnw3m8.2nvkc3PzMN.', '测试主人', '主人', 1
WHERE NOT EXISTS (SELECT 1 FROM `账号` WHERE `登录名` = 'owner');

INSERT INTO `账号` (`登录名`, `密码`, `姓名`, `角色`, `是否启用`)
SELECT 'staff', '$2a$10$QPPEJkymZHIs1P/c2CbxfOpCGjhQl5OymzjZnw3m8.2nvkc3PzMN.', '测试客服', '客服', 1
WHERE NOT EXISTS (SELECT 1 FROM `账号` WHERE `登录名` = 'staff');

INSERT INTO `宠物档案` (`主人编号`, `名称`, `物种`)
SELECT a.`编号`, '团团', '猫'
FROM `账号` a
WHERE a.`登录名` = 'owner'
  AND NOT EXISTS (
    SELECT 1 FROM `宠物档案` p WHERE p.`主人编号` = a.`编号` AND p.`名称` = '团团'
  );
