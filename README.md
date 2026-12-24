# 基于 SpringBoot 的电影评分预测与个性化推荐系统

课程设计项目：MovieLens 100K 数据集 + ItemCF（纯 Java 手写算法）+ SpringBoot 3 + MyBatis-Plus 后端，前端为独立 Vue3 工程（前后端分离）。

## 技术栈

- 后端：SpringBoot 3.3.5（Java 21）+ MyBatis-Plus 3.5.7 + MySQL 8
- 算法：纯 Java 实现，不依赖任何机器学习库，`algorithm` 包不引用 Spring
- 前端：`frontend/` 独立工程，Vue3（Composition API，`<script setup>`）+ Vite + Element Plus + Axios + Vue Router + Pinia + ECharts

## 目录结构

```
movie-rec
├── pom.xml
├── sql/schema.sql                       # 建库建表脚本
├── data/ml-100k/                        # MovieLens 100K 数据集（自行下载）
├── frontend/                            # ★ 独立前端工程（前后端分离）
│   ├── package.json
│   ├── vite.config.js                   # /api 代理到 http://localhost:8080
│   └── src/
│       ├── main.js / App.vue
│       ├── api/request.js / index.js    # Axios 封装与接口
│       ├── stores/user.js               # Pinia 登录态 / 当前用户
│       ├── router/index.js              # 路由与登录守卫
│       ├── layouts/MainLayout.vue
│       └── views/                       # Login / Recommend / Predict / Experiment
└── src/main/
    ├── resources/application.yml
    └── java/com/example/movierec
    ├── MovieRecApplication.java
    ├── common/                          # 统一返回 Result、全局异常处理
    ├── config/                          # MyBatis-Plus 分页、CORS、启动自动导入
    ├── controller/                      # Auth / Movie / Rating / Recommend
    ├── service/                         # User / Movie / Rating / Recommend / Experiment
    ├── algorithm/                       # ★ 算法层
    │   ├── ItemSimilarityCalculator.java   # 相似度矩阵（Cosine/Pearson/修正 Cosine）
    │   ├── RatingPredictor.java            # Top-K 加权评分预测
    │   ├── TopNRecommender.java            # Top-N 推荐 + 冷启动兜底
    │   ├── UserBasedCF.java                # UserCF（对照实验用）
    │   ├── MetricsEvaluator.java           # RMSE / MAE / Precision@K / Recall@K
    │   ├── RatingData.java / Neighbor.java / SimilarityMetric.java
    ├── entity/                          # User / Movie / Rating
    ├── dto/                             # RecommendItem / PredictionDetail / Experiment*
    ├── mapper/                          # UserMapper / MovieMapper / RatingMapper
    └── util/MovieLensLoader.java        # 解析 u.data / u.item / u.user 批量入库
```

## 运行步骤

### 1. 建库建表

```bash
mysql -uroot -p < sql/schema.sql
```

数据库连接配置在 `src/main/resources/application.yml`，默认 `root / 123456`，按本机修改。

### 2. 准备 MovieLens 100K 数据

下载 `ml-100k.zip`（GroupLens 官网）并解压到 `movie-rec/data/ml-100k/`，确保该目录下有：

```
data/ml-100k/u.data
data/ml-100k/u.item
data/ml-100k/u.user
```

启动时若 `t_rating` 为空且检测到 `u.data`，会自动导入；也可手动触发（`reset=true` 会清空后重导）：

```bash
curl -X POST "http://localhost:8080/api/movies/import?dir=./data/ml-100k&reset=true"
```

### 3. 启动后端

```bash
cd d:/users/rjgc/movie-rec
mvn spring-boot:run
```

后端只提供 `/api/**` 接口，端口 8080。首次点击「生成推荐」会离线计算物品相似度矩阵并缓存（100K 数据约数秒），之后请求直接查缓存。

### 4. 启动前端

```bash
cd d:/users/rjgc/movie-rec/frontend
npm install
npm run dev
```

浏览器打开 <http://localhost:5173>，使用用户 ID 1（或 1~943 任意 ID）+ 默认密码 `123456` 登录。Vite 已将 `/api` 代理到后端 8080，无需处理跨域；生产构建可执行 `npm run build`，产物在 `frontend/dist/`。

## 主要接口

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/auth/users` | 用户列表（MovieLens 用户 1~943，默认密码 123456） |
| POST | `/api/auth/login` | `{userId, password}` 演示登录 |
| GET | `/api/movies?keyword=&page=&size=` | 电影分页搜索 |
| GET | `/api/movies/{id}` | 电影详情 |
| POST | `/api/movies/import?dir=&reset=` | 导入 MovieLens 数据 |
| POST | `/api/ratings` | 新增/修改评分 `{userId, movieId, rating}` |
| GET | `/api/ratings/user/{userId}` | 某用户的历史评分 |
| GET | `/api/recommend/{userId}?n=10&k=20&metric=COSINE` | Top-N 推荐列表 |
| GET | `/api/predict?userId=1&movieId=1&k=20&metric=COSINE` | 评分预测 + 邻居贡献明细 |
| POST | `/api/recommend/refresh` | 重建内存模型 |
| POST | `/api/experiment/run` | 按参数运行单次实验 |
| POST | `/api/experiment/all` | 一键运行报告所需的 3 组 10 次对照实验 |

## 对照实验说明（对应第二题 20 分）

`POST /api/experiment/all` 按 80% 训练 / 20% 测试随机划分（固定 seed=42），返回三张表：

1. **算法对比**：全局均分基线 vs UserCF vs ItemCF（Cosine，K=20）
2. **相似度对比**：Cosine vs Pearson vs 修正 Cosine（ItemCF，K=20）
3. **邻居数 K 对比**：K = 5 / 10 / 20 / 40（ItemCF，Cosine）

指标：RMSE、MAE 衡量评分预测误差；Precision@10、Recall@10 以测试集中评分 ≥4 的电影作为「用户真正喜欢」，衡量 Top-N 推荐命中率；覆盖率 = 推荐结果覆盖的不同电影数 / 训练集电影数。

## 算法层与业务层边界（对应第三题 40 分答辩）

- `controller / service / mapper / entity` 负责登录、电影管理、评分入库、参数接收与页面返回；
- `algorithm` 包只依赖 JDK 集合：`ItemSimilarityCalculator` 离线算相似度 → `RatingPredictor` 加权预测 → `TopNRecommender` 排序取 Top-N → `MetricsEvaluator` 计算指标；
- `RecommendService` / `ExperimentService` 是二者之间的胶水：从数据库读评分组装 `RatingData`，调用算法层，返回 DTO。

## 答辩演示顺序

1. 智能推荐：用户 1 → 生成推荐 → 展示 Top-10 及预测评分。
2. 评分预测：用户 1、电影 1 → 展示预测分与相似邻居贡献表。
3. 实验对比：一键运行 → 对比三张指标表，说明 K 值增大时误差/命中率与耗时的权衡。
4. 打开 `algorithm` 包讲相似度公式和预测公式，强调业务与算法彻底解耦。
