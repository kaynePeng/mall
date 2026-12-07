# 康康集市 · 商城与运营后台

单店自营的社交电商系统。一套 uni-app 代码同时产出 **微信小程序** 与 **H5**，配一套独立的 Vue3 + Element Plus 运营后台和两个 Spring Boot 服务。

C 端主链路：浏览 → 搜索 → 加购 → 选券 / 积分抵扣 → 下单 → 微信支付 → 发货 → 确认收货 → 评价 / 售后。后台覆盖商品、类目、轮播、订单、售后、评价、会员、优惠券、秒杀和经营看板。

## 系统截图

**商城（H5，390 × 844 手机视口）**

| 首页：频道、轮播、秒杀、新人专享 | 限时秒杀：场次倒计时与限购 |
| --- | --- |
| ![商城首页](docs/screenshots/mall-home.png) | ![限时秒杀](docs/screenshots/mall-seckill.png) |

| 商品详情：秒杀价、评价摘要、SKU | 确认订单：优惠券 + 积分抵扣 |
| --- | --- |
| ![商品详情](docs/screenshots/mall-detail.png) | ![确认订单](docs/screenshots/mall-confirm.png) |

| 购物车：服务端真源、库存校验 | 我的：会员等级、积分、优惠券 |
| --- | --- |
| ![购物车](docs/screenshots/mall-cart.png) | ![个人中心](docs/screenshots/mall-user.png) |

| 会员等级：成长值与积分倍率 | 订单列表：五种状态与动作 |
| --- | --- |
| ![会员等级](docs/screenshots/mall-member.png) | ![订单列表](docs/screenshots/mall-orders.png) |

**管理后台（1440 × 900 桌面视口）**

| 经营看板：销售趋势、退款、待办 | 商品管理：筛选、上下架、SKU |
| --- | --- |
| ![经营看板](docs/screenshots/admin-dashboard.png) | ![商品管理](docs/screenshots/admin-goods.png) |

| 订单管理：按状态筛选、发货 | 售后管理：审核、收货、登记退款 |
| --- | --- |
| ![订单管理](docs/screenshots/admin-order.png) | ![售后管理](docs/screenshots/admin-after-sale.png) |

| 秒杀管理：场次、价格、库存、限购 | 会员管理：等级、成长值、启停 |
| --- | --- |
| ![秒杀管理](docs/screenshots/admin-seckill.png) | ![会员管理](docs/screenshots/admin-member.png) |

## 功能清单

**C 端（小程序 / H5）**

- 首页：频道横滑、轮播、限时秒杀、新人专享、双列推荐，搜索框吸顶
- 分类：一级左栏 + 二级宫格 + 分类商品
- 搜索：关键词、排序（综合 / 销量 / 价格升降）、价格区间、仅看有货、分页
- 商品详情：主图轮播、秒杀价、SKU 选择、收藏、分享、评价列表
- 购物车：服务端为真源，改数量 500ms 防抖，库存与上架状态校验
- 结算：地址、优惠券自动选优、积分抵扣（100 积分 = 1 元，最高抵券后金额 50%）、备注、金额明细
- 支付：微信 JSAPI / 小程序支付，前端轮询订单状态，只认服务端回调
- 订单：全部 / 待付款 / 待发货 / 待收货 / 已完成，取消、确认收货、再次购买、物流单号与轨迹时间线（需配置快递查询凭证，未配置时只展示单号）
- 售后：仅退款 / 退货退款，选原因、写描述，进度查询
- 评价：订单行维度 1–5 星与文字评价，商品详情展示评价摘要
- 会员与积分：四级会员（0 / 500 / 1500 / 3000 成长值），1 元 = 1 成长值，积分倍率 1 / 1.2 / 1.5 / 2，积分流水
- 其他：地址管理、优惠券、收藏、手机号验证码登录（H5 非微信环境）

**管理后台**

- 经营看板：今日销售额 / 支付单数、今日与累计退款、待发货、待处理售后、会员总数、在售商品、近 7 日销售趋势、最新订单
- 商品管理：列表筛选、新增 / 编辑、图集与主视频、SKU、上下架、删除
- 类目管理、首页轮播管理、素材上传（MinIO）
- 订单管理：多条件查询、详情、发货（物流公司 + 单号）、物流轨迹查看与刷新、备注、关闭待付款
- 售后管理：审核通过 / 拒绝、确认收到退货、登记退款
- 评价管理：显示 / 隐藏、商家回复、删除
- 会员管理：昵称 / 手机号查询、等级与成长值、账号启停
- 优惠券：模板增改、启停、向用户发券
- 秒杀：新建场次（商品 / SKU、秒杀价、库存、限购、起止时间）、启停、删除
- 系统管理：账号、角色与菜单授权、操作审计、登录日志看板

**系统能力**

- 未支付订单 30 分钟自动关闭，回滚库存、优惠券、积分和秒杀库存
- 微信支付回调验签 + 解密 + 幂等
- 操作审计（admin / mall 分平台）与登录日志
- 双 JWT 隔离：C 端 token 调 `/api/admin/**` 返回 401

## 技术栈

| 层 | 选型 |
| --- | --- |
| 康康集市商城 | uni-app（Vue 3 编译版）+ Vite 5 + TypeScript + Pinia + SCSS（rpx） |
| 后台前端 | Vue 3 + Element Plus + Vite 5 + ECharts |
| 后端 | Spring Boot 3.3.5 + Java 21 + MyBatis-Plus 3.5.7 |
| 存储 | MySQL 8（utf8mb4 / InnoDB）、MinIO |
| 外部 | 微信登录（小程序 / 公众号）、微信支付 API v3、短信（可插拔，默认未接） |

## 目录结构

```
mall/
├─ docker-compose.yml   # 一键部署：MySQL / MinIO / 两个后端 / H5 / 后台
├─ .env.example         # 可覆盖的端口与口令（默认全部注释）
├─ frontend/            # uni-app 前端（小程序 + H5），H5 端口 5174；含 Dockerfile + nginx.conf
│  └─ src/
│     ├─ api/           # 接口层，按业务域拆分（goods/cart/order/user/pay/seckill/review）
│     ├─ components/    # NavBar / PriceTag / GoodsCard / EmptyState
│     ├─ pages/         # 主包：首页 / 分类 / 购物车 / 我的
│     ├─ pagesGoods/    # 分包：列表 / 详情 / 搜索 / 秒杀
│     ├─ pagesOrder/    # 分包：确认订单 / 订单列表与详情 / 评价 / 售后
│     ├─ pagesUser/     # 分包：登录 / 地址 / 优惠券 / 积分 / 会员 / 收藏
│     ├─ platform/      # 多端差异隔离（登录、支付、分享）
│     ├─ stores/        # Pinia
│     └─ pages.json     # 页面与分包配置
├─ admin/               # 管理后台前端（Vue3 + Element Plus），端口 5175；含 Dockerfile + nginx.conf
├─ backend/             # Maven 父工程；Dockerfile 两阶段构建两个服务镜像
│  ├─ mall-common/      # Result/异常、entity、mapper、JWT、审计
│  ├─ mall-server/      # 商城服务 8080，负责建表与种子
│  └─ mall-admin-server/# 管理后台服务 8081
└─ docs/                # 设计文档与系统截图
```

## 本地启动

前置：JDK 21、Maven、Node 18+、Docker。

1. 起基础服务（MySQL 3306，MinIO 9000 API / 9001 控制台，账号 admin / Admin@123456，bucket `mall`）。

```powershell
docker start mysql minio
```

2. 编译后端（PATH 里默认 JDK 17，必须显式指定 21）。

```powershell
$env:JAVA_HOME='C:\software\softwarePackage\jdk_21'
cd backend
mvn -q -DskipTests package
```

3. 先起商城服务（建表与种子都在这里），再起后台服务。

```powershell
java -jar mall-server/target/mall-server.jar
java -jar mall-admin-server/target/mall-admin-server.jar
```

4. 起前端。

```powershell
cd frontend
npm install
npm run dev:h5          # http://localhost:5174/pages/home/index

cd ..\admin
npm install
npm run dev             # http://localhost:5175
```

访问地址：

| 端 | 地址 | 说明 |
| --- | --- | --- |
| 商城 H5 | http://localhost:5174/pages/home/index | history 路由，不要写成 `/#/pages/...` |
| 管理后台 | http://localhost:5175 | 本地账号 `admin` / `admin123` |
| 商城接口 | http://localhost:8080 | Swagger：`/swagger-ui.html` |
| 后台接口 | http://localhost:8081 | `/api/admin/**` |

H5 登录：手机号 + 验证码，任意 11 位手机号首次登录会自动建号；dev 环境固定验证码 `123456`（登录页会自动填入）。dev 环境另有 `POST /api/auth/login/dev` 联调登录。种子数据里的会员、订单、优惠券挂在演示用户上，登录后看到空数据属正常。

## Docker 一键部署

整栈 6 个容器（MySQL、MinIO、商城服务、后台服务、H5、运营后台），本机不需要装 JDK / Maven / Node。

```powershell
docker compose up -d --build
```

首次构建约 10 分钟（下载 Maven 依赖 + 两个前端），之后靠 BuildKit cache 只剩编译；日常 `docker compose up -d` 秒级。

只改了一个服务时：

```powershell
docker compose build mall-server && docker compose up -d mall-server
# 服务名：mall-server / mall-admin-server / mall-h5 / mall-admin
```

| 镜像 | 内容 |
| --- | --- |
| `mall-server:latest` | 商城服务，8080 |
| `mall-admin-server:latest` | 后台服务，8081，等商城服务 healthy 后才起 |
| `mall-h5:latest` | H5 静态站，nginx 反代 `/api` 与 `/minio/` |
| `mall-admin-web:latest` | 运营后台，反代到 8081 |

**访问地址**（对外端口与容器内一致）

| 端 | 地址 | 说明 |
| --- | --- | --- |
| 商城 H5 | http://localhost | history 路由，深链接可直接刷新 |
| 运营后台 | http://localhost:81 | `admin` / `admin123`；两个前端都监听 80，后台错开到 81 |
| 商城服务 | http://localhost:8080 | 直连排查用，正常走 H5 的 `/api` |
| 后台服务 | http://localhost:8081 | `/api/admin/**` |
| MinIO API | http://localhost:9000 | 素材、图片走这里 |
| MinIO 控制台 | http://localhost:9001 | `admin` / `Admin@123456` |
| MySQL | 127.0.0.1:3306 | root / root，库 `mall` |

端口被占用时新建 `.env` 覆盖同名变量（可用变量见 `.env.example`，`.env` 已 gitignore）。改 MinIO 端口要同步 `MINIO_PUBLIC_BASE_URL`，换局域网 IP 或域名同理。

两个 Java 服务默认堆 `-Xmx768m` / `-Xmx384m`，要调就在 compose 的 `environment` 里覆盖 `JAVA_OPTS`。

```powershell
docker compose logs -f mall-server   # 看建表与种子日志
docker compose down                  # 停栈，保留数据卷
docker compose down -v               # 连同 MySQL / MinIO 数据一起删
```

这是**演示与联调栈**，跑 dev profile（开放 `/api/auth/login/dev`、短信固定 `123456`、默认口令 `admin123`），生产要换密钥、关 dev 开关、加 HTTPS。种子数据的商品图指向 `127.0.0.1:9000`，对象不在 MinIO 数据卷里，图片会 404，用后台「商品素材上传」重传即可。

## 常用命令

```powershell
# 后端
cd backend
mvn -q -DskipTests package        # 一次构建全部模块（common / logistics / server / admin-server）

# C 端
cd frontend
npm run dev:h5
npm run dev:mp-weixin             # 产物 dist/dev/mp-weixin，用微信开发者工具导入
npm run type-check
npm run build:h5
npm run build:mp-weixin

# 后台
cd admin
npm run dev
npm run type-check
npm run build
```

### 经营看板演示数据

看板空着不好看时，用测试铺一批**走真实业务链路**的订单（下单、支付、关单、确认收货、售后都调 service，库存扣减与销量累加是真的发生）：

```powershell
cd backend
$env:DEMO_SEED='true'    # 开关：不设这个变量，mvn test 不会写库
mvn -pl mall-server -am test "-Dtest=DemoSalesSeedTest" "-Dsurefire.failIfNoSpecifiedTests=false"
```

- 覆盖最近 7 天、116 单、18 个演示会员；用户 `openid_mp` 以 `demo_openid_` 开头，订单 `created_by='demo-seed'`，和手工测试数据分得开。
- 幂等：先按 `demo_openid_%` 清掉上一批并按明细回滚库存与销量，再重新铺，可反复跑；跑完会打印 7 天趋势。
- 两处走不了业务代码（发货、售后审核退款都在 `mall-admin-server`，mall-server 测试够不到），直接落 `shipped` / `refunded` 状态；订单时间戳落库后统一回拨到历史上（只改时间，不改状态）。
- `-pl` 必须带 `-am`：`--also-make`，把同工程的 `mall-common` / `mall-logistics` 一起构建，否则 mall-server 找不到这两个 jar（`Could not resolve dependencies ... (absent)`）。

## 配置要点

| 变量 | 作用 | 本地默认 |
| --- | --- | --- |
| `APP_JWT_SECRET` | C 端与后台共用的 JWT 密钥 | 内置开发值，生产必须覆盖 |
| `APP_DEV_LOGIN_ENABLED` | 是否开放 `/api/auth/login/dev` | dev `true`，prod `false` |
| `APP_SMS_ENABLED` / `APP_SMS_DEV_FIXED_CODE` | 短信通道与本地固定验证码 | 关闭 / `123456` |
| `ADMIN_BOOTSTRAP_USERNAME` / `ADMIN_BOOTSTRAP_PASSWORD` | 首次启动自动建管理员 | `admin` / `admin123` |
| `WX_MP_APP_ID`、`WX_H5_APP_ID` | 小程序、公众号 AppID | 空 |
| `WX_PAY_*`、`WX_ENABLED` | 微信支付 API v3 凭证与开关 | 空 / `false` |
| `MINIO_ENDPOINT`、`MINIO_BUCKET` | 素材存储 | `http://127.0.0.1:9000`、`mall` |
| `ORDER_UNPAID_TIMEOUT_MINUTES` | 未支付订单关闭时长 | 30 |
| `EXPRESS_ENABLED`、`EXPRESS_EBUSINESS_ID`、`EXPRESS_APP_KEY` | 快递鸟物流轨迹查询（免费版即可） | `false` / 空 |

微信能力未配置时接口返回明确错误码（如 `PAY_NOT_CONFIGURED`、`WX_NOT_CONFIGURED`、`SMS_NOT_CONFIGURED`），不会伪造成功。

物流轨迹：在[快递鸟](https://www.kdniao.com/reg)注册企业账号 → 实名认证 → 开通「在途监控（免费版）」→ 后台取 `EBusinessID` 与 `AppKey`，配成上面三个环境变量后重启**商城与管理端两个服务**（两边各有一份配置）。凭证不全时启动日志会给 WARN，订单详情退回「只展示单号 + 可复制自行查询」，不伪造轨迹。

前端环境变量在 `frontend/.env.*`：`VITE_API_BASE`（小程序域名）、`VITE_H5_API_BASE`（默认 `/api`，走 Vite 代理）、`VITE_WX_APPID`。

## 关键约定

- **金额**：全库 `INT` 存分，展示层用 `utils/format` 转元，禁止浮点运算；金额一律服务端计算。
- **订单状态机**：`unpaid → paid → shipped → completed`，`unpaid → closed`；只能经 service 校验后修改。
- **库存**：下单即扣，关单 / 取消归还；支付只加销量；退货确认时才回库存且只回一次。
- **优惠券**：一个订单一张，下单占用、关单释放、支付核销。
- **积分**：下单按 1 积分 = 1 分抵扣，上限为券后金额 50%，关单退回；支付成功按实付 1 元 = 1 积分 × 等级倍率赠送。
- **秒杀**：一次只能买一个秒杀商品，校验场次时间、库存与每人限购，关单回滚秒杀库存。
- **权限**：后台菜单 `perm` 与接口 `@RequirePerm` 同源，无角色账号视为超管。
- **多端**：业务代码只调 `src/platform`，不直接写 `uni.login` / `uni.requestPayment` / `window.location`。

## 文档

| 文档 | 内容 |
| --- | --- |
| [康康集市整体方案设计](docs/康康集市整体方案设计.md) / `.docx` | 定位、架构、数据模型、接口契约、版本路线 |
| [康康集市功能设计说明书](docs/康康集市功能设计说明书.md) / `.docx` | 每个功能的流程、规则与验收 |
| [待完善功能设计文档](docs/待完善功能设计文档.md) / `.docx` | 缺口清单与实现进度 |
| [康康集市蓝图方案](docs/康康集市蓝图方案.md) | 目标态、能力全景、里程碑 |
| [小程序优化方案](docs/小程序优化方案.md) | 视觉令牌、组件与页面方案 |
| [AGENTS.md](AGENTS.md) | 代码与数据硬约束，改代码前必读 |

## 已知限制

- 微信支付、短信需要自备凭证，仓库里跑不通真实支付 / 真实发短信。
- 物流轨迹用快递鸟免费版：只覆盖申通、圆通、百世、极兔四家，其余公司查不到节点会一直显示「物流信息更新中」；免费版每日 500 次查询、套餐有效期 6 个月。每日额度是**进程内计数**，两个服务各算各的，两边 `EXPRESS_DAILY_QUOTA` 之和不要超过真实额度。
- 售后退款为人工登记，不调用微信退款接口。
- 定时关单按单实例设计，多实例部署前需要分布式锁。
- 后台登录失败锁定尚未实现；生产需在网关层加限流。
- 小程序端需在微信后台配置合法域名，`manifest.json` 的 appid 需自行填写。