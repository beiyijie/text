# ApiTestForge 接口测试平台

> 基于 Spring Boot + React 的接口测试、AI 用例生成、接口执行、压测与测试报告平台。

![Java](https://img.shields.io/badge/Java-17-orange)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-brightgreen)
![React](https://img.shields.io/badge/React-18-blue)
![TypeScript](https://img.shields.io/badge/TypeScript-5-blue)
![MySQL](https://img.shields.io/badge/MySQL-8.0-blue)
![License](https://img.shields.io/badge/License-MIT-yellow)

---

## 项目简介

ApiTestForge 是一个面向接口测试场景的全栈平台，支持从 OpenAPI/Swagger 文档导入接口，维护测试用例，执行接口测试，生成测试报告，并接入 AI 自动生成接口测试用例。

当前版本已完成接口测试平台 MVP，并新增了单接口压测能力。适合用于接口调试、回归测试、自动化测试用例沉淀、接口健康验证和轻量级性能压测。

---

## 功能亮点

| 模块 | 功能 |
| --- | --- |
| 用户登录 | JWT 登录认证、当前用户信息获取 |
| 项目管理 | 项目创建、编辑、项目概览 |
| 环境管理 | 多环境 Base URL、请求头、变量、超时时间配置 |
| 接口导入 | 支持 Swagger / OpenAPI 文档导入接口 |
| 接口管理 | 按项目、模块、方法、路径查看接口 |
| 测试用例 | 用例新增、编辑、复制、启停、删除 |
| AI 生成用例 | 配置 OpenAI 兼容模型，基于接口信息生成测试用例草稿 |
| 接口执行 | 单用例执行、单接口批量执行、模块/项目批量执行 |
| 测试报告 | 执行历史、通过率、失败原因、请求响应明细 |
| 接口压测 | 已有接口直接发起压测，统计 QPS、P95、平均耗时和错误摘要 |

---

## 核心流程

```text
导入 OpenAPI 文档
        ↓
生成 / 编辑接口测试用例
        ↓
选择运行环境执行接口测试
        ↓
查看测试报告与失败原因
        ↓
对重点接口发起轻量压测
```

---

## 技术架构

```text
frontend/
  React + TypeScript + Vite + Ant Design
  负责项目管理、接口管理、用例管理、报告展示、AI 配置、压测入口

backend/
  Spring Boot + MyBatis-Plus + MySQL
  负责认证、接口导入、用例生成、接口执行、压测执行、报告统计

database/
  MySQL
  保存用户、项目、环境、接口、用例、执行记录、AI 配置、压测记录
```

---

## 界面功能

| 页面 | 说明 |
| --- | --- |
| 登录页 | 使用账号密码登录系统 |
| 项目列表 | 查看和管理测试项目 |
| 项目概览 | 查看接口数量、用例数量、最近运行情况 |
| 接口列表 | 浏览导入后的接口 |
| 接口详情 | 查看接口信息、参数结构、测试用例、执行记录、压测记录 |
| 用例管理 | 手动维护接口测试用例 |
| AI 配置 | 配置 AI 模型地址、API Key 和模型名 |
| 测试报告 | 查看每次执行的通过率、请求地址、响应状态和失败原因 |
| 压测弹窗 | 选择环境、并发数、持续时间，发起接口压测 |

---

## 已实现接口能力

### 接口测试

- 单个测试用例执行
- 单个接口下所有启用用例执行
- 模块级批量执行
- 项目级批量执行
- 请求头、请求参数、请求体变量替换
- 状态码断言
- JSONPath 断言
- 响应时间断言

### AI 用例生成

- 支持 OpenAI Compatible API
- 支持配置 Base URL、API Key、模型名
- 根据接口名称、方法、路径、请求结构、响应结构生成用例草稿
- 生成后可编辑再保存为正式用例
- AI 不可用时自动回退到规则生成

### 接口压测

- 选择已有接口发起压测
- 可选择已有测试用例作为请求来源
- 支持并发数配置
- 支持持续时间配置
- 统计总请求数、成功数、失败数
- 统计 QPS、平均耗时、最小耗时、最大耗时、P95
- 保存压测记录和错误摘要

---

## 本地运行

### 1. 准备数据库

```bash
mysql -u<username> -p<password> < backend/src/main/resources/db/schema.sql
mysql -u<username> -p<password> < backend/src/main/resources/db/seed.sql
```

如果是已有数据库，按需导入迁移 SQL：

```bash
mysql -u<username> -p<password> apitestforge < backend/src/main/resources/db/migrations/20260511_add_ai_config.sql
mysql -u<username> -p<password> apitestforge < backend/src/main/resources/db/migrations/20260511_add_performance_test.sql
```

### 2. 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端默认端口：

```text
http://localhost:8080
```

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端默认地址：

```text
http://localhost:5173
```

### 4. 默认账号

```text
username: admin
password: admin123
```

---

## 数据库配置

后端数据库连接配置位于：

```text
backend/src/main/resources/application.yml
```

请根据自己的 MySQL 服务地址、数据库名、账号和密码进行配置。生产环境建议不要把真实账号、密码、服务器地址等敏感信息直接提交到公开仓库。

---

## 目录结构

```text
ApiTestForge
├── backend
│   ├── src/main/java/com/apitestforge
│   │   ├── common          # 通用响应、异常、JSON 工具
│   │   ├── modules
│   │   │   ├── ai          # AI 配置
│   │   │   ├── auth        # 登录认证
│   │   │   ├── endpoint    # 接口与模块管理
│   │   │   ├── environment # 环境管理
│   │   │   ├── execution   # 接口执行
│   │   │   ├── generation  # 用例生成
│   │   │   ├── importer    # OpenAPI 导入
│   │   │   ├── performance # 接口压测
│   │   │   ├── project     # 项目管理
│   │   │   ├── report      # 测试报告
│   │   │   └── testcase    # 测试用例
│   │   └── security        # JWT 安全配置
│   └── src/main/resources/db
│       ├── schema.sql
│       ├── seed.sql
│       └── migrations
└── frontend
    └── src
        ├── api             # 前端接口请求
        ├── components      # 公共组件
        ├── pages           # 页面
        └── router          # 路由入口
```

---

## 后续规划

- AI 生成用例适配项目响应规范
- 更丰富的断言类型兼容
- 压测任务后台异步执行
- 压测实时曲线
- JMeter / k6 脚本导入
- CI/CD 定时回归测试
- 更细粒度的权限控制
