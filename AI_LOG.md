# AI 使用日志（AI_LOG）

> 项目：游戏战队与赛事报名平台（game-team-platform）
> 仓库：`Taojiaxuan/javaee-cd-2026-24110741113-taojiaxuan`
> 作者：陶嘉轩（24110741113，2024级软件工程2班）　搭档：唐宇
> 记录起始：2026-11-03　最后更新：2026-12-30

## 1. 概述

本项目开发过程中使用 AI 编程助手（Claude Code，Anthropic 官方 CLI）辅助完成部分编码、重构、文档与部署脚本工作。所有 AI 产出均经作者人工审查，并在本机（Windows 11 + JDK 11 + Tomcat 9 + MySQL 8）实际构建、部署、浏览器验证后提交；未经验证的 AI 输出不会进入仓库。

## 2. AI 工具与协作方式

| 项目 | 说明 |
| --- | --- |
| AI 工具 | Claude Code（Anthropic 官方命令行编程助手） |
| 使用方式 | 对话式下达任务 → AI 读取/修改代码 → 本地构建与部署验证 → 人工检查后提交 |
| 推送方式 | 开发环境 `github.com:443` 不可直连，使用 GitHub REST API（`api.github.com`）推送提交 |
| 人工负责 | 需求确认、代码审查、本机部署验证、截图取证、搭档配对部署验证 |

## 3. AI 使用记录（按时间）

| 日期 | 任务 | AI 参与内容 | 结果 / 对应提交 |
| --- | --- | --- | --- |
| 2026-11-03 | 初始版本 | 辅助搭建 Spring Boot + MyBatis-Plus 版赛事报名平台骨架 | `12f8db4` 初始提交 |
| 2026-11-30 | 技术栈迁移 | 将项目从 Spring Boot 3 + MyBatis-Plus 重构为 Java EE 8（`javax.servlet`）+ JSP/JSTL 1.2 + 原生 JDBC，war 包部署 Tomcat 9；删除启动类 / Controller / Mapper / application.yml，新增 Servlet、JDBC DAO、DBUtil / JsonUtil | `95883c3` |
| 2026-11-30 | 实验一保留 | finalName / README 统一为 game-team-platform，新增 HelloServlet（`/hello`） | `4df09e0` |
| 2026-12-01 | 登录与鉴权 | LoginServlet / LogoutServlet / AuthFilter（白名单 + Session 拦截）/ login.jsp / 头部登录态导航与注销入口 | `a9ee20a` `61627f9` `49d1fc2` `3364906` `c894351` |
| 2026-12-01 | 页面路由 | PageServlet 增加 `/team/list` 直达路由 | `96a41d1` |
| 2026-12-01 | 健康检查 | 新增 `HealthServlet`（`GET /health`）：执行 `SELECT 1` 探测数据库，返回 `status`（ok/degraded）、`db`（ok/error）、`dbError`、`configSource`（env/db.properties）的 JSON，数据库正常 HTTP 200、异常 HTTP 503；随后将其加入 `AuthFilter` 白名单（修复 `/health` 被登录过滤器 302 拦截的问题） | `e33348d` `a14d0b2` |
| 2026-12-01 | 部署工件 | 根目录 `sql/init.sql`（幂等建库建表 + 种子数据）、`deploy/check.bat` 验证脚本、`config/app.properties.example` 配置模板、`Dockerfile` + `docker-compose.yml`（未实测，可选工件） | `17d4e83` `5c90ee0` `c50db07` `15ab170` `60fdf49` |
| 2026-12-01 | 文档 | `DEPLOY.md` 部署手册（环境 / 构建 / 环境变量 / 8 类故障排查）；README 重写（快速开始 / 业务规则 / 健康检查 / 配对部署验证 / 截图） | `9e71e34` `8150a3c` |
| 2026-12-01 | 细节修正 | web.xml 注释措辞调整（清除 jakarta 字样残留） | `4b286d2` |
| 2026-12-28 | 文档补齐 | 新增本 `AI_LOG.md`、`docs/需求文档.md`、`docs/架构与数据库设计.md`；README 增加「文档」小节与目录结构条目 | `f38b70f` `aaceb46` |
| 2026-12-28 | 反馈修订 | 按教师评审意见修订：需求文档补全 FR-01-4 白名单完整清单；架构文档统一表名为小写并新增技术选型迁移对比说明；`sql/init.sql` 整理建表注释结构（澄清 tournament 建表语句）；README 快速开始补全 Tomcat 部署命令；本日志补全健康检查任务记录 | 本次提交 |
| 2026-12-30 | 二轮反馈修订 | 按第二轮评审意见：`DBUtil` 由 `DriverManager` 改用 **HikariCP 连接池**（惰性初始化 / 失败自动重试 / `AppLifecycleListener` 卸载时关闭并注销驱动，新增 `DB_POOL_MAX` / `DB_POOL_MIN_IDLE` / `DB_POOL_TIMEOUT_MS` 环境变量）；四个 Service 的重复校验统一封装为 `requireXxx` 方法；新增 JUnit 5 边界单元测试 `RegistrationServiceTest`（29 个用例，桩 DAO 不依赖数据库）；架构文档技术栈表补全 Service / DAO 层与连接池、增加连接池设计与统一校验说明；DEPLOY.md 新增 Tomcat 调优建议（第 7 节）与连接池故障排查；新增 `docs/演示脚本与测试用例.md`（中期演示脚本 + 边界用例清单 + 压测自测） | 本次提交（feature 分支合入） |

## 4. 典型任务与提示词要点

> 以下为任务级摘要记录，完整对话保留在作者本地开发会话中。

1. **技术栈迁移**：将项目从 Spring Boot 3 + MyBatis-Plus（`jakarta.*`）重构为 Java EE 8（`javax.servlet`）+ JSP/JSTL + JDBC，war 部署 Tomcat 9；不改业务功能；排除 JSTL 传递依赖的旧版 servlet/jsp API，避免与 Tomcat 9 冲突。
2. **登录鉴权**：实现 Session 登录（演示账号 admin / 123456）、注销、Filter 统一拦截；白名单放行登录页 / 登录接口 / 静态资源 / 健康检查 / 实验一接口；未登录 302 跳转登录页。
3. **报名业务规则**：报名时依次校验赛事存在且在报名中、未过报名截止时间、战队存在、队员人数满足要求、未达报名战队上限、同一战队不能重复报名；违规抛出携带中文提示的业务异常。
4. **健康检查**：新增 `HealthServlet`（`GET /health`）——执行 `SELECT 1` 探测数据库连通性，返回应用状态 `status`（ok/degraded）、数据库状态 `db`（ok/error）、异常信息 `dbError`、配置来源 `configSource`（env / db.properties）的 JSON；数据库连通返回 HTTP 200，否则 HTTP 503；并将其加入 `AuthFilter` 白名单，避免被登录过滤器 302 拦截。
5. **部署工件**：`sql/init.sql` 可重复执行的幂等脚本（先 DROP 再 CREATE + 种子数据）；`DEPLOY.md` 覆盖环境要求、构建、数据库初始化、环境变量注入、故障排查；`deploy/check.bat` 部署后自检。
6. **文档补充**：依据代码与提交历史生成 README、需求文档、架构与数据库设计文档。
7. **反馈修订**：按教师评审意见补全需求文档 FR-01-4 白名单完整清单、统一架构文档表名为小写、新增技术选型迁移前后对比说明、整理 `sql/init.sql` 建表注释结构、补全 README 快速开始的 Tomcat 部署步骤。
8. **连接池改造**：`DBUtil` 由 `DriverManager` 每次新建连接改为 HikariCP 连接池（HikariCP 5.0.1 + slf4j-api/slf4j-nop 1.7.36）；连接池惰性初始化——数据库不可用时应用照常启动、`/health` 返回 503 degraded，数据库恢复后下一次请求自动重建连接池；池初始化失败的运行期异常包装为 `SQLException` 保持 DAO 层异常约定；`AppLifecycleListener#contextDestroyed` 依次关闭连接池、停止 MySQL `AbandonedConnectionCleanupThread`、注销本应用注册的 JDBC 驱动，消除 Tomcat 停止时的泄漏警告。
9. **统一业务校验 + 边界单元测试**：Service 层将「不存在 / 状态不合法」等重复判断提取为 `requireXxx` 私有方法（`RegistrationService` 的 `requireTournament` / `requireRegistrationOpen` / `requireBeforeDeadline` / `requireTeam` / `requireEnoughMembers` / `requireCapacity` / `requireNotDuplicated` / `requireRegistration`，以及其余三个 Service 的同类方法）；`RegistrationService` 增加包内构造器注入 DAO 以便测试；新增 `RegistrationServiceTest`（JUnit 5，29 个用例，桩 DAO 不依赖数据库）覆盖 R1–R7 边界（人数刚好达标、上限-1、截止时间将来/为空、`teamSize`/`maxTeams` 为空、校验先后顺序）与审核 / 删除用例，`mvn test` 全部通过。
10. **中期演示准备**：新增 `docs/演示脚本与测试用例.md`——演示前准备清单、约 10 分钟演示流程脚本（含业务规则现场触发话术）、边界测试用例清单（手工 TC 用例与 `RegistrationServiceTest` 自动化用例一一对应）、连接池压测自测方法。

## 5. 人工验证记录

- 作者本机（Windows 11 + JDK 11 + Tomcat 9 + MySQL 8）完成数据库初始化、`mvn clean package` 构建、WAR 部署与浏览器功能验证，界面截图见 `docs/screens/`。
- 搭档唐宇在独立环境（Windows 11 + JDK 11 + Tomcat 9 + MySQL 8）按 `DEPLOY.md` 完成部署，并以 admin 账号登录验证，证据截图见 `docs/screens/partner-deploy.png`。
- `Dockerfile` / `docker-compose.yml` 为可选工件，编写环境未安装 Docker，**未实测**（已在 README / DEPLOY.md 中注明）。
- 2026-12-30（二轮修订后）：`mvn clean package` 构建成功且 `mvn test` 29 个单元测试全部通过；WAR 部署 Tomcat 9.0.85 验证：MySQL 未启动时 `/health` 返回 503 degraded（连接池优雅降级），启动 MySQL 后再次访问 `/health` 自动恢复 200 ok；登录、战队列表、报名列表及 R2/R3/R5/R7 业务规则提示经连接池实时验证正常；停 Tomcat 日志无连接 / 线程 / 驱动泄漏警告。

## 6. 声明

本仓库代码与文档在 AI 辅助下完成，作者对全部内容负责。AI 生成的代码与文档均经作者逐项检查，并通过本机构建、部署、运行验证后方才提交。
