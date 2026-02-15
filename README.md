# Genshin: Stellar Impact

前后端分离的回合制战斗项目，玩法类似崩坏星穹铁道。后端基于 Java（Spring Boot），前端基于 React + Vite，本地部署。

## 项目结构

```
anime-battle-system/
├── backend/          # Java Spring Boot 后端（端口 8080）
├── frontend/         # React + Vite 前端（端口 5173）
└── README.md
```

## 环境要求

- **后端**：JDK 17+、Maven 3.6+
- **前端**：Node.js 18+、npm 或 pnpm

## 快速启动

### 1. 启动后端

```bash
cd backend
mvn spring-boot:run
```

后端将在 http://localhost:8080 运行，API 前缀为 `/api`。

### 2. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端将在 http://localhost:5173 运行，开发模式下会代理 `/api` 到后端。

### 3. 使用

浏览器打开 http://localhost:5173，点击「开始战斗」进入战斗。当前为示例数据：我方（旅行者、派蒙）vs 敌方（史莱姆），按速度顺序回合制出招。

## 核心玩法说明

- **回合制**：按角色速度决定行动顺序，每回合轮流行动。
- **技能类型**：普攻、战技、终结技（类似星穹铁道）。
- **战斗流程**：创建战斗 → 轮到己方时选择技能与目标 → 执行行动 → 直至一方全灭。

## API 概览

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | /api/characters | 获取所有可选角色 |
| GET | /api/skills | 获取所有技能 |
| POST | /api/battle/create | 创建战斗（body: `{ "allyIds": [], "enemyIds": [] }`） |
| GET | /api/battle/{sessionId} | 获取战斗状态 |
| POST | /api/battle/action | 执行一次行动（body: sessionId, actorId, skillId, targetId） |

## 后续可扩展

- 数据库持久化（角色、技能、战斗记录）
- 更多角色与技能、元素克制、 buff/debuff
- 行动条/能量条、终结技充能
- 前端 UI 与动效增强

## 许可证

MIT
