# 宠物档案模块交付包

智能宠物健康档案与在线问诊平台 —— 档案部分（UC03 新建档案、UC04 查看档案、UC05 登记健康记录、按宠物查阅档案）。

## 目录结构

```
宠物档案模块/
├── README.md                         本说明
├── docs/
│   ├── 档案模块-分析与设计.md         需求 + 建模 + 设计（可直接并入报告第 3、4 章）
│   ├── 接口约定-档案模块补充.md       补齐团队《接口约定.md》的档案部分
│   └── 测试用例与执行记录.md          单元测试 + 功能测试用例与结果（报告第 6 章）
├── uml/
│   ├── *.puml / *.png                7 张图：系统用例图、分析类图、4 张顺序图、设计类图
│   └── IBM Rose 重画步骤.md           指导书要求的 Rose 重画说明
└── code/                             档案模块代码 + 可运行演示工程
    ├── pom.xml                       演示工程构建文件（Spring Boot 3.3.5 / Java 21 / H2）
    └── src/
        ├── main/java/com/smartpet/
        │   ├── web/pet/PetArchiveController.java        ★档案模块
        │   ├── service/PetArchiveService.java            ★档案模块（档案控制）
        │   ├── service/PetArchiveQuery.java              ★档案模块（只读查阅，只填方法体）
        │   ├── service/PetArchiveView.java               ★档案模块
        │   ├── service/HealthRecordView.java             ★档案模块
        │   ├── domain/Pet.java, HealthRecord.java        ★实体（字段与 schema.sql 一致）
        │   ├── repository/PetRepository.java             ★档案模块
        │   ├── repository/HealthRecordRepository.java    ★档案模块
        │   ├── SmartPetDemoApplication.java              ○仅演示
        │   ├── security/*                                ○仅演示（小组工程已有）
        │   └── web/DemoLoginController.java              ○仅演示
        └── main/resources/templates/
            ├── pet/list.html, form.html, detail.html     ★档案模块页面
            └── login.html                                ○仅演示
```

★ = 提交给小组工程的文件；○ = 仅本地演示用，提交时不要复制。

## 一、并入小组工程（正式）

1. 只复制上表 ★ 标注的文件到小组工程对应目录（目录约定见团队《项目说明.md》）：
   - `web/pet/PetArchiveController.java` → `src/main/java/com/smartpet/web/pet/`
   - `service/*.java`、`domain/*.java`、`repository/*.java` → 对应包。
   - `templates/pet/*.html` → `src/main/resources/templates/pet/`。
2. 若小组工程已存在 `Pet`、`HealthRecord` 实体或 `PetArchiveQuery` 类，**保留小组版本**：
   - 实体字段已冻结，不要覆盖。
   - `PetArchiveQuery.findByPetId` 只复制方法体，不改签名。
3. 确认 `CurrentUser.find()` 可用（返回 `Optional<CurrentAccount>`，含 `id()`、`role()`）。
4. 按《接口约定-档案模块补充.md》更新团队接口约定文档。
5. 用团队方式启动：`mvn spring-boot:run`（MySQL 8，先执行 `db/schema.sql`、`db/seed.sql`）。
6. 运行单元测试：`mvn test`（用 Mockito 模拟 Repository，不需要数据库）。

## 二、本机独立演示（无需 MySQL / Navicat）

演示工程用 H2 内存库并自带极简登录，只为让你快速验证档案模块流程。

1. 确保已装 **Java 21** 和 **Maven 3.9+**。
2. 在 `code/` 目录执行：

   ```bash
   mvn spring-boot:run
   ```

3. 浏览器打开 `http://localhost:8080/login`，任意账号密码登录，即进入 `/pets`。
4. 体验：新建档案 → 查看详情 → 登记健康记录 → 观察记录按日期排列。
5. 跑单元测试：`mvn test`（演示工程与正式工程的单元测试代码相同）。

> 本机若无 Maven：可下载 Apache Maven 3.9.9 解压并把 `bin` 加入 PATH，或使用 IDE（IntelliJ / VS Code）直接运行 `SmartPetDemoApplication`。

**验证状态**：代码与 23 个单元测试已编写完成，但当前这台机器未安装 Maven（下载因网络超时失败），因此**尚未实际编译运行**。请在有 Maven 的环境执行 `mvn test` 验证；测试结果请回填到 `docs/测试用例与执行记录.md`，不要预填通过。

## 三、遵守的团队约定（自检清单）

- [x] 技术栈 Spring Boot 3 + Thymeleaf + Java 21，页面与业务同进程
- [x] 路径统一 `/pets`，模板放 `templates/pet`
- [x] 主人编号取自 `CurrentUser.find()`，不接受表单传入
- [x] 只使用已建好的「宠物档案」「健康记录」表，不改字段含义
- [x] 不新增状态值，类型取值与 schema 的中文 CHECK 一致
- [x] 不做修改、删除档案与记录的功能
- [x] `PetArchiveQuery.findByPetId` 只读，供问诊模块在回复前调用，返回空时不提交回复
- [x] 每个操作都有不依赖数据库的单元测试
- [x] 接口约定已补齐
