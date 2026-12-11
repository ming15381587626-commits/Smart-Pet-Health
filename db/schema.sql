-- 智能宠物健康档案与在线问诊平台
-- 表结构与系统设计一致。取值使用中文。不要增加「已撤回」状态，也不要加业务字段。
-- 本文件可在 Navicat 中对库 smart_pet 执行，也可由 Codespaces 的 MySQL 容器首次启动时自动执行。

CREATE TABLE IF NOT EXISTS `账号` (
  `编号` BIGINT NOT NULL AUTO_INCREMENT,
  `登录名` VARCHAR(64) NOT NULL,
  `密码` VARCHAR(100) NOT NULL COMMENT 'BCrypt 哈希，不是明文',
  `姓名` VARCHAR(64) NOT NULL,
  `角色` VARCHAR(16) NOT NULL,
  `是否启用` TINYINT(1) NOT NULL DEFAULT 1,
  PRIMARY KEY (`编号`),
  UNIQUE KEY `uk_账号_登录名` (`登录名`),
  CONSTRAINT `ck_账号_角色` CHECK (`角色` IN ('主人', '客服', '管理员'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `宠物档案` (
  `编号` BIGINT NOT NULL AUTO_INCREMENT,
  `主人编号` BIGINT NOT NULL,
  `名称` VARCHAR(64) NOT NULL,
  `物种` VARCHAR(8) NULL,
  `品种` VARCHAR(64) NULL,
  `性别` VARCHAR(8) NULL,
  `出生日期` DATE NULL,
  `备注` VARCHAR(255) NULL,
  PRIMARY KEY (`编号`),
  KEY `idx_宠物档案_主人编号` (`主人编号`),
  CONSTRAINT `fk_宠物档案_主人` FOREIGN KEY (`主人编号`) REFERENCES `账号` (`编号`),
  CONSTRAINT `ck_宠物档案_物种` CHECK (`物种` IS NULL OR `物种` IN ('猫', '狗', '其他'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `健康记录` (
  `编号` BIGINT NOT NULL AUTO_INCREMENT,
  `宠物编号` BIGINT NOT NULL,
  `类型` VARCHAR(16) NOT NULL,
  `发生日期` DATE NOT NULL,
  `内容` VARCHAR(500) NOT NULL,
  PRIMARY KEY (`编号`),
  KEY `idx_健康记录_宠物编号` (`宠物编号`),
  CONSTRAINT `fk_健康记录_宠物` FOREIGN KEY (`宠物编号`) REFERENCES `宠物档案` (`编号`),
  CONSTRAINT `ck_健康记录_类型` CHECK (`类型` IN ('疫苗接种', '驱虫', '就诊', '体重'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `问诊工单` (
  `编号` BIGINT NOT NULL AUTO_INCREMENT,
  `宠物编号` BIGINT NOT NULL,
  `主人编号` BIGINT NOT NULL,
  `症状说明` VARCHAR(500) NOT NULL,
  `状态` VARCHAR(16) NOT NULL,
  PRIMARY KEY (`编号`),
  KEY `idx_问诊工单_宠物编号` (`宠物编号`),
  KEY `idx_问诊工单_主人编号` (`主人编号`),
  CONSTRAINT `fk_问诊工单_宠物` FOREIGN KEY (`宠物编号`) REFERENCES `宠物档案` (`编号`),
  CONSTRAINT `fk_问诊工单_主人` FOREIGN KEY (`主人编号`) REFERENCES `账号` (`编号`),
  CONSTRAINT `ck_问诊工单_状态` CHECK (`状态` IN ('待受理', '处理中', '已结束'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS `工单消息` (
  `编号` BIGINT NOT NULL AUTO_INCREMENT,
  `工单编号` BIGINT NOT NULL,
  `作者编号` BIGINT NOT NULL,
  `种类` VARCHAR(8) NOT NULL,
  `内容` VARCHAR(500) NOT NULL,
  `时间` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`编号`),
  KEY `idx_工单消息_工单编号` (`工单编号`),
  KEY `idx_工单消息_作者编号` (`作者编号`),
  CONSTRAINT `fk_工单消息_工单` FOREIGN KEY (`工单编号`) REFERENCES `问诊工单` (`编号`) ON DELETE CASCADE,
  CONSTRAINT `fk_工单消息_作者` FOREIGN KEY (`作者编号`) REFERENCES `账号` (`编号`),
  CONSTRAINT `ck_工单消息_种类` CHECK (`种类` IN ('回复', '补充'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
