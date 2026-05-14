# 面试刷题平台 (Interview Platform)

面向求职者的面试刷题平台，支持分词搜索题目、在线刷题、刷题记录日历回顾。管理员可创建题库与题目，并进行批量管理操作。

## 技术栈

| 技术 | 用途 |
|---|---|
| **Spring Boot** | 应用框架 |
| **MySQL** | 关系型数据库 |
| **Redis** | 缓存、分布式锁、分布式会话 |
| **Elasticsearch** | 题目全文检索（IK 分词器） |
| **Druid** | 数据库连接池与 SQL 监控 |
| **HotKey** | 热点数据自动探测与缓存 |
| **Sa-Token** | 用户认证、同端互斥登录 |
| **Sentinel** | 流量控制与熔断降级 |
| **Nacos** | 配置中心（动态 IP 黑名单） |
| **MyBatis-Plus** | ORM 框架 |

## 功能概览

### 用户端
- 账号注册 / 登录（Sa-Token + Redis 分布式会话）
- 关键词分词搜索题目（Elasticsearch）
- 刷题模式：查看题目、折叠/展开答案
- 个人刷题记录日历（按日期统计刷题数量）

### 管理端
- 题库管理（创建、编辑、删除）
- 题目管理（创建、编辑、删除、批量 Excel 导入导出）
- 题目与题库的关联维护
- 用户管理与角色分配
- Druid SQL 监控面板

### 系统安全
- Sa-Token 同端互斥登录（新设备登录挤下线）
- Sentinel 接口限流与熔断
- Nacos 动态 IP 黑名单过滤
- HotKey 热点题目自动缓存

## 项目结构

```
interview-platform/
├── src/main/java/com/god/interview/
│   ├── controller/       # REST 接口层
│   ├── service/          # 业务逻辑层
│   ├── mapper/           # MyBatis 数据访问层
│   ├── config/           # 配置类（跨域、连接池、Redisson、HotKey 等）
│   ├── esdao/            # Elasticsearch DAO
│   ├── sentinel/         # Sentinel 限流/熔断处理
│   ├── satoken/          # Sa-Token 权限实现
│   ├── blackfilter/      # Nacos 动态 IP 黑名单
│   └── job/              # 定时任务
├── src/main/resources/
│   ├── application.yml          # 主配置文件
│   ├── application-prod.yml     # 生产环境配置
│   └── mapper/                  # MyBatis XML 映射文件
├── sql/                  # 建表 SQL 与 ES 索引映射
├── sentinel/             # Sentinel 规则配置
├── document/             # 前端界面截图
└── interviewer-next-frontend/  # 前端项目 (Next.js)
```

## 前端界面

### 主页
![主页](document/主页展示.png)

### 登陆 & 注册
| 登陆 | 注册 |
|---|---|
| ![登陆](document/登陆页面展示.png) | ![注册](document/注册页面展示.png) |

### 题目与题库
| 题库管理 | 题目管理 | 题目浏览 |
|---|---|---|
| ![题库](document/题库管理页面展示.png) | ![题目管理](document/题目管理页面展示.png) | ![题目](document/题目展示.png) |

### 用户管理
![用户管理](document/用户管理界面展示.png)

## 环境要求

- JDK 8+
- MySQL 8.0+
- Redis 6.0+
- Elasticsearch 7.x（需安装 IK 分词器插件）
- Nacos Server
- Etcd（HotKey 依赖）

## 快速启动

### 1. 初始化数据库

执行 `sql/create_table.sql` 创建表结构。

### 2. 配置基础服务

确保 MySQL、Redis、Elasticsearch、Nacos、Etcd 已启动，并根据实际环境修改 `application.yml` 中的连接地址。

### 3. 启动后端

```bash
mvn spring-boot:run
```

默认运行在 `http://localhost:8101/api`，Knife4j 接口文档位于 `http://localhost:8101/api/doc.html`，Druid 监控位于 `http://localhost:8101/api/druid`。

### 4. 启动前端

```bash
cd interviewer-next-frontend
npm install
npm run dev
```