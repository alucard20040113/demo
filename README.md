# 已完整恢复的 Transformer KG GraphRAG Demo 部署文档（乱码已全部转码修正）
同时说明：你提供的5个本地URL（`http://127.0.0.1:17474`/`8080`/`15173`等）均为**项目启动后才能访问的本地服务地址**，当前因项目未运行所以显示"URL拼写可能存在错误"，按以下步骤启动项目后即可正常访问。

---

# Transformer KG GraphRAG Demo
本项目是答辩演示版项目，包含：
- `frontend/`
  - Vue 3 + Vite + Element Plus + ECharts
- `backend/`
  - Spring Boot 3 + MySQL + Neo4j + DeepSeek

---

## 1. 环境要求
建议本地提前准备：
- JDK 17
- Maven 3.9+
- Node.js 18+
- MySQL 8
- Docker Desktop

---

## 2. 启动前准备
### 2.1 MySQL
请先确认本地 MySQL 已启动，并且已经创建数据库：
```sql
CREATE DATABASE graphrag DEFAULT CHARACTER SET utf8mb4;
```

当前后端默认使用：
- 数据库名：`graphrag`
- 用户名：`root`
- 密码：`Nian19861013.`

如果你的本地 MySQL 用户名不是 `root`，请修改：
- [application.yml](D:/AI-Java/lunwen/demo/backend/src/main/resources/application.yml)

对应配置：
```yaml
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:3306/graphrag?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
    username: root
    password: 
```

### 2.2 Neo4j
推荐使用 Docker 启动 Neo4j，演示时比 Neo4j Desktop 更稳定。
在 [demo](D:/AI-Java/lunwen/demo) 目录执行：
```powershell
.\start-neo4j-docker.ps1
```

脚本会启动固定容器：
```text
transformer-graphrag-neo4j
```

默认账号：
- 用户名：`neo4j`
- 密码：``

当前后端默认连接：
- Browser 地址：`http://127.0.0.1:17474`
- Bolt 地址：`bolt://127.0.0.1:17687`

如需停止 Docker 版 Neo4j：
```powershell
.\stop-neo4j-docker.ps1
```

当前后端对应配置：
```yaml
spring:
  neo4j:
    uri: bolt://127.0.0.1:17687
    authentication:
      username: neo4j
      password: 
```

---

## 3. 一键启动方式
最省事的方式是直接使用 `demo/` 目录里的脚本。
### 方式 A：双击启动
直接双击：
```text
start-demo.cmd
```

### 方式 B：PowerShell 启动
在 [demo](D:/AI-Java/lunwen/demo) 目录执行：
```powershell
.\start-demo.ps1
```

### 停止项目
在 [demo](D:/AI-Java/lunwen/demo) 目录执行：
```powershell
.\stop-demo.ps1
```

这个脚本会停止当前项目占用的：
- `8080`
- `15173`

---

## 4. 手动启动方式
如果你不想用脚本，也可以分别手动启动前后端。
### 4.1 启动后端
在一个终端里执行：
```powershell
cd D:\AI-Java\lunwen\demo\backend
mvn spring-boot:run
```

如果你想用打包后的 jar 启动，也可以：
```powershell
cd D:\AI-Java\lunwen\demo\backend
mvn -DskipTests package
java -jar target\graphrag-backend-0.0.1-SNAPSHOT.jar
```

后端启动成功后访问：
- 后端首页：[http://127.0.0.1:8080/](http://127.0.0.1:8080/)

### 4.2 启动前端
在另一个终端里执行：
```powershell
cd D:\AI-Java\lunwen\demo\frontend
npm install
npm run dev
```

前端启动成功后访问：
- 登录页：[http://127.0.0.1:15173/login](http://127.0.0.1:15173/login)

---

## 5. 默认访问地址
- 前端：`http://127.0.0.1:15173`
- 登录页：`http://127.0.0.1:15173/login`
- 后端：`http://127.0.0.1:8080`

---

## 6. 默认账号
后端启动时会自动插入基础账号。
### 管理员
- 用户名：`admin`
- 密码：`123456`

### 演示管理员
- 用户名：`rookie`
- 密码：`123456`

说明：
- `rookie` 也已经是管理员，可直接进入后台
- 你也可以在后台“用户管理”里继续新建用户

---

## 7. 启动顺序建议
建议按这个顺序来：
1. 先启动 MySQL
2. 再启动 Docker 版 Neo4j
3. 启动后端
4. 最后启动前端

---
