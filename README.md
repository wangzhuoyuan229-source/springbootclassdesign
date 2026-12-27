# 技能环｜基于 Spring Boot 的校园技能交换平台

技能环是一个面向校园的技能互助平台。学生可以发布“我能教什么、我想学什么”的交换需求，系统寻找两人互教或三人循环互补的组合；通过邀请确认、教学确认、课后评价、举报审核和信用流水完成整个交换闭环。管理员在独立后台查看用户信用与教学评价、管理需求和技能分类、启停账号并审核退出原因和举报。

## 技术栈

| 层次 | 技术与实现 |
|---|---|
| 基础框架 | Spring Boot 3.5.16、Java 17、Maven |
| Web | Spring MVC、Thymeleaf 页面外壳、原生 JavaScript/CSS 模块 |
| 认证与安全 | Spring Security 会话登录、BCrypt、CSRF、服务端角色校验 |
| 数据库访问 | **Spring Data JPA + Hibernate**：9 张表全部映射为 `@Entity`，通过 `JpaRepository` 的派生查询、JPQL 与 `@Modifying` 更新完成全部读写 |
| 数据库 | MySQL 8，共 9 张业务表 |
| 缓存 | Spring Cache + Redis，缓存技能分类 `catalog`，TTL 10 分钟 |
| 测试 | JUnit 5 单元测试 + 真实接口端到端回归 + 无头浏览器页面冒烟测试 |

> 持久层统一使用 Spring Data JPA：实体位于 `loop.persistence`（技能分类 `Skill` 位于 `catalog`），仓库位于同一包。邀请占用、信用更新等使用 JPQL 条件更新和 JPA 悲观写锁（`@Lock(PESSIMISTIC_WRITE)`），不再使用 MyBatis 或 JdbcTemplate。

## 四个功能模块与负责人

| 成员 | 职责 | 对应主要代码 |
|---|---|---|
| 组员一（组长/核心开发） | 总体设计、技术架构、数据库设计、智能匹配算法、系统集成 | `SkillLoopApplication`、`common`、`matching`、`dashboard`、`schema.sql`、`application.yml`、`pom.xml` |
| 组员二（后端开发） | 用户注册登录、个人信息管理、技能发布、技能需求管理 | `auth`、`config/SecurityConfig`、`profile`、`offer`、`static/js/offers.js` 对应后端 |
| 组员三（后端开发） | 技能环邀请、交换流程、信用评分、用户评价、后台管理 | `circle`、`credit`、`review`、`admin`、`catalog`、`static/js/circles.js`、`static/js/admin.js` 对应后端 |
| 组员四（前端开发） | 页面设计、前端交互、接口联调、系统测试、文档整理 | `templates`、`style.css`、`static/js/*.js`、`docs/测试与验收.md`、`README.md` |

更详细的文件归属、接口契约与协作规范见 [docs/团队协作与模块分工.md](docs/团队协作与模块分工.md)。

## 分层与目录

```text
src/main/java/loop/
├── SkillLoopApplication.java       # 启动入口、@EnableCaching（组员一）
├── common/                         # 公共断言、当前用户、统一异常（组员一）
├── config/SecurityConfig.java      # 登录过滤链、BCrypt（组员二）
├── auth/                           # 登录页、注册、注册校验、UserDetailsService（组员二）
├── profile/                        # 个人资料展示数据、头像上传（组员二）
├── offer/                          # 需求发布、查询、下架（组员二）
├── matching/                       # 两人/三人匹配算法与推荐分（组员一）
├── dashboard/                      # GET /data 聚合各模块（组员一系统集成）
├── persistence/                    # 9 张表的 JPA 实体与 Repository（数据库设计组员一，各模块业务查询）
├── catalog/                        # Skill JPA 实体、Repository、Redis 分类缓存（组员三）
├── circle/                         # 邀请、答复、退出、确认已学、超时（组员三）
├── credit/                         # 信用加减分、流水（组员三）
├── review/                         # 教学评价、成员举报（组员三）
└── admin/                          # 分类维护、账号启停、举报审核（组员三）

src/main/resources/
├── application.yml                 # 数据库、JPA、Redis、权重等配置（组员一）
├── schema.sql                      # 9 张表、约束、初始技能分类（组员一）
├── templates/                      # login.html、index.html（组员四）
└── static/
    ├── style.css                   # 全站样式（组员四）
    └── js/                         # core → offers → matching → circles → profile → admin → app（组员四）

src/test/java/loop/
├── auth/RegistrationServiceTest.java
└── matching/MatchingServiceTest.java
```

## 快速开始

### 1. 准备环境

安装 JDK 17+、Maven 3.6.3+、MySQL 8、Redis。创建独立的本地数据库和最小权限应用账号（示例名称 `skillloop`，请自行设置密码）：

```sql
CREATE DATABASE skillloop CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'skillloop'@'localhost' IDENTIFIED BY '你的本地密码';
CREATE USER 'skillloop'@'127.0.0.1' IDENTIFIED BY '你的本地密码';
GRANT ALL PRIVILEGES ON skillloop.* TO 'skillloop'@'localhost';
GRANT ALL PRIVILEGES ON skillloop.* TO 'skillloop'@'127.0.0.1';
```

不要把真实密码写进仓库。应用启动时读取 `schema.sql`，自动创建九张表并写入五个初始技能分类。

### 2. 配置环境变量

必须设置 `DB_PASSWORD`，其余有默认值：

| 变量 | 默认值 | 说明 |
|---|---|---|
| `DB_PASSWORD` | 无，必填 | 应用数据库账号密码 |
| `DB_USER` | `skillloop` | 应用数据库账号 |
| `DB_PORT` | `3306` | MySQL 端口 |
| `REDIS_PORT` | `6379` | Redis 端口 |

macOS/Linux：`export DB_PASSWORD='你的密码'`；Windows PowerShell：`$env:DB_PASSWORD='你的密码'`。

### 3. 构建、测试、运行

```bash
mvn clean package
java -Dfile.encoding=UTF-8 -jar target/skillloop-1.jar --server.address=127.0.0.1
```

访问 <http://127.0.0.1:8080>，在登录页注册新账号。`mvn test` 会运行 6 个单元测试；`mvn clean package` 会同时运行测试并生成可执行 JAR。

### 4. 可选：导入演示学生与需求

本地演示数据包含管理员和四个学生账号，仅限隔离的本地演示环境。

macOS 双击 `启动演示.command` 即可启动独立 MySQL、Redis 和应用。首次启动会自动导入账号和四条交换需求，打开 [登录页](http://127.0.0.1:18087/login) 后直接登录，无需注册。

手动启动时，仅在全新的独立演示库完成建表后执行一次以下命令。已用一键脚本导入的库无需重复执行。

```bash
mysql -u "$DB_USER" -p --default-character-set=utf8mb4 skillloop < demo.sql
```

## 角色与操作权限

普通用户登录后进入「探索」，可发布需求、查看匹配、发起或接受邀请。管理员默认进入「审核中心」，直接访问普通用户的匹配或技能环页面也会回到审核中心。服务端拒绝管理员的 `post`、`invite` 和 `accept` 操作，匹配时也会排除管理员名下的旧需求。

| 后台页面 | 可以执行的操作 |
|---|---|
| 审核中心 | 查看退出原因和举报，决定驳回或扣分 |
| 用户与评价 | 查看所有账号的信用分和教学平均星级，展开查看逐条星级和评语，启停普通账号 |
| 需求管理 | 搜索、筛选和下架可用需求 |
| 技能分类 | 查询、新增、编辑和删除分类 |
| 信用流水 | 查看全体用户的信用变动及原因 |

信用分和教学评分分别统计。未收到评价时显示「暂无评价」，不计为零星。

## 一次完整演示的顺序

1. 用不同浏览器/无痕窗口登录小王、小李、小张；未导入演示数据时先注册至少三位普通用户并发布互补需求。
2. 小王进入“智能匹配”：其他成员信用分为小李 95、小张 93 时，三人组合得分 `0.6×94 + 0.4×93 = 93.6`，高于小陈的 90。
3. 小王邀请；小李、小张在“我的技能环”刷新并接受，状态变“进行中”。
4. 三人分别确认自己学到的课程；全部确认后状态“已完成”，授课人信用 +1；学员可评价。
5. 第二轮交换中，先确认一节课，再点击「退出技能环」。取消时交换继续。确认退出必须填写原因，最多 200 字，纯空白无效。退出后全环变为「已终止」，释放占用的需求，保留已完成课程和信用记录，已完成课程仍可评价。
6. 管理员在「审核中心」查看退出原因。系统自动生成待审核记录，无需其他成员另行举报。退出不会立即扣分，核实无故退出扣 5 分，其他违规扣 10 分，同一事件只记一次信用流水。
7. 打开「用户与评价」，核对授课人的信用分、平均星级和展开后的评语，再到「信用流水」核对加扣分记录。
8. 管理员修改技能分类，观察 `app.out.log` 的“技能分类缓存未命中，查询 MySQL”只在缓存失效后出现；Redis TTL 为 600 秒。

## 关键设计

- **匹配**：以可用 `offer` 为有向边，先找两人互教，再找三人循环互补；路径中用户不重复。权重 `loop.average-weight` 可配置。
- **需求占用与防重复**：邀请时服务端重新验证合法路径，按需求 id 升序执行 `UPDATE ... WHERE cid IS NULL AND visible=1`，影响行数不足即回滚。
- **教学与信用**：确认已学使用 `done=0` 条件更新与技能环行锁；`ledger.ref` 唯一约束防止重复加分/扣分，信用限制 0～100。
- **缓存**：`CatalogService.list()` 使用 `@Cacheable("catalog")`，`save()` 使用 `@CacheEvict(allEntries=true)`；删除/修改分类后下一次读取重新查 MySQL。
- **错误处理**：`Checks.require` 断言失败或数据库访问异常由 `GlobalExceptionHandler` 转为 HTTP 400 固定提示，不向前端泄露堆栈。
- **前端模块化**：`core.js` 统一状态/请求，各业务页面一个脚本，`app.js` 负责 hash 路由。页面接口路径与原版保持兼容。
- **全 JPA 持久层**：`Person`、`Skill`、`Offer`、`Circle`、`MemberLink`、`Lesson`、`Review`、`Complaint`、`LedgerEntry` 九个实体映射九张表；可用需求、任务、评价等使用 JPQL 构造器投影；条件占用、下架、信用扣分等使用 `@Modifying` JPQL；行锁使用 `@Lock(LockModeType.PESSIMISTIC_WRITE)`。

详细架构见 [docs/架构设计.md](docs/架构设计.md)，测试与验收记录见 [docs/测试与验收.md](docs/测试与验收.md)，分工协作约定见 [docs/团队协作与模块分工.md](docs/团队协作与模块分工.md)。

## 已知限制与改进方向

- 持久层已全部使用 Spring Data JPA；复杂批量更新通过 `@Modifying` JPQL 实现，底层 SQL 由 Hibernate 生成。当前没有直接使用 JdbcTemplate/MyBatis，也未写数据库专属 native SQL。
- 匹配对每条需求枚举两层候选，适合小规模演示；更大规模需按技能建立索引、改写 SQL/图搜索并做性能测试。
- 超时为惰性处理，只在访问 `/data` 或提交操作时触发，没有定时任务；进行中的教学没有自动超时。
- 头像将 Base64 存 `MEDIUMTEXT`，仅做 1MB 与首字节类型判断；生产可换对象存储和严格图片校验。
- 当前为单机 Session、无自动化 UI E2E 脚本入库；已有 JUnit 单元测试、真实接口端到端回归和浏览器冒烟验证。并发邀请、大数据量尚未做压力测试。
- 物理外键未启用，主要依靠应用校验、事务、行锁和唯一约束。生产环境应补充显式外键、监控、自动化集成测试和真实压力测试。
