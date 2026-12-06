# AGENTS.md — 商城项目（微信小程序 + H5）改代码约定

> 面向所有修改本仓库代码的 Agent。改代码前先读完本文件。
> 本文件是本仓库唯一的规范来源；未覆盖的细节以实际落地代码为准。

## Ponytail - lazy senior dev（编码风格与改动范围）

懒资深开发者思路：最好的代码是没写的代码。用最少的新代码解决**整个**问题（YAGNI，不提前抽象），但不许借"最小"少做任务要求的活。

**改前先划范围**：读任务和它要碰的代码，列出这次改动必须触达的位置（调用方、测试、fixture、配置、导出），以及可能被破坏的东西（数据被破坏或暴露、调用方失效）。范围内的必须做完，范围外的新功能不加，并用一句话点名跳过。

**按顺序取第一个能完全跑通的方案**

1. 这个功能 / 选项 / 灵活性真的需要存在吗？不需要就跳过；
2. 本仓库已有同类 helper / service / 写法？照周边代码的用法复用；
3. 语言标准库或平台原生能力？优先用；
4. 已安装的依赖？直接用，绝不为了几行代码新加依赖；
5. 能否一行写完且读者一眼看懂？一行；
6. 否则：能跑通的最小代码。

**护栏（不许借 YAGNI 砍掉）**

- 懒的是方案，不是改动本身：任务要求的每部分都要做完，含因改动而失效的调用方、类型定义、配置。
- 修 bug 前先 grep 该函数的全部调用方，在共享代码里一次改根因，别在调用点各自打补丁。
- 新写的非平凡逻辑（分支、循环、金额或支付、库存扣减）要留一个小测试或启动自检；琐碎改动不必。
- 有已知限制的走捷径，用一行注释标出：`shortcut: <限制>, <何时该升级>`。
- 绝不砍：入参校验（`@Valid`）、防数据丢失的错误处理、安全、用户明确要求的东西。
- 注释只写代码表达不出的"为什么"，一行即可；不写"以后可能会用"的抽象与样板。
- 删除优于新增；**只做有语义的类型转换**（entity→VO 必做，金额/时间格式只转一次，落在唯一转换点）；不做无关义的形态搬运。
- 转换必须显式且类型安全：entity / DTO 字段一律用包装类型（`Integer` / `Long`），不用 `Object` / `any`；包装类比较用 `equals`。
- 每轮答复结尾用一两行交代：这次省掉了什么、没验证什么、用户需要知道的风险。

## 0. 项目结构

```
mall/
├─ frontend/   # 前端：uni-app + Vue3 + TS，一套代码产出 mp-weixin 与 h5（src/、package.json、vite.config.ts 都在这里）
├─ backend/    # 后端父工程（Maven 多模块，Spring Boot 3.3.5 + MyBatis-Plus + MySQL 8）
│  ├─ mall-common/       # 公共层：Result/异常、entity、mapper、JWT 与鉴权、通用配置
│  ├─ mall-logistics/    # 物流域：快递查询与轨迹缓存（被两个服务依赖，不反向依赖订单表）
│  ├─ mall-server/       # 商城服务（小程序/H5 用户端），端口 8080，负责建表与种子
│  └─ mall-admin-server/ # 管理后台服务（/api/admin/**，端口 8081），不做 sql 初始化
└─ admin/      # 管理后台前端：Vue3 + Element Plus，端口 5175
```

根目录只放 `AGENTS.md` / `README.md` / `docs/`；前端命令一律先 `cd frontend`。早期内存 mock 与 Node 草案已删除，不要再加回去。

同工作区里另有能源管理项目，只作为**后端分层写法参考**；两个项目独立，不要跨项目改动，也不要把它的能源业务表、菜单权限搬过来。

## 1. 常用命令（改完必须验证）

```powershell
# 后端编译：PATH 里默认 JDK 17，项目要 21，必须显式指定
$env:JAVA_HOME='C:\software\softwarePackage\jdk_21'
cd C:\workspace\my-workspace\mall\backend
mvn -q -DskipTests package          # 父工程一次构建全部模块（common / logistics / server / admin-server）

# 后端启动（两个进程：商城 8080 / 管理后台 8081；接口都自带 /api 前缀，代理不做 rewrite）
java -jar mall-server/target/mall-server.jar
java -jar mall-admin-server/target/mall-admin-server.jar

# 前端
cd C:\workspace\my-workspace\mall\frontend
npm run dev:h5          # http://localhost:5174（5173 常被其他项目的前端占用，strictPort 固定 5174）
npm run dev:mp-weixin   # 产物 dist/dev/mp-weixin，用微信开发者工具导入
npm run type-check
npm run build:h5

# 管理后台前端（独立目录，Vite 代理 /api -> 127.0.0.1:8081）
cd C:\workspace\my-workspace\mall\admin
npm install             # 首次
npm run dev             # http://localhost:5175，本地账号 admin / admin123
npm run type-check
npm run build
```

### 本地环境（跑不起来、数据不对，九成是这几条）

- 数据库：Docker 容器 `mysql`（root/root，3306），库 `mall`，utf8mb4 + InnoDB。
- 建表与种子：`mall-server` 的 `spring.sql.init.mode=always` 启动时执行，改 `schema.sql` / `data.sql` 必须重启商城服务；`mall-admin-server` 是 `never`，**先起 8080 再起 8081**。
- 素材：MinIO 容器 `minio`（API 9000 / 控制台 9001，admin / Admin@123456，bucket `mall`）；图片与商品主视频都走 `POST /api/admin/upload`。
- 时区：`MallApplication` 已 `TimeZone.setDefault(Asia/Shanghai)`，**不要再靠 `-Duser.timezone`**；缺它 `create_time` 会少 8 小时、超时关单提前触发。
- 本地登录：`/api/auth/login/dev` 固定 `dev_openid_local`，反复登录还是同一个账号。
- H5 是 history 路由（`manifest.json` / `pages.json` 的 `h5.router.mode=history`、`base=/`）：地址形如 `http://localhost:5174/pages/index/index`，**不要写 `/#/pages/...`**（`platform/h5.ts` 的分享链接同此）；改这个配置要重启 dev server。生产静态托管必须配 `try_files $uri $uri/ /index.html`，否则刷新深链接 404。
- 进程与提交：后端由用户在 IDEA 调试运行，**不要擅自杀掉用户的 Java / Node 进程**；可以本地 `git commit`，但**每次 commit 前必须先跟用户确认**（说清要提交哪些文件、消息怎么写），用户明确说「不用确认」时才直接提交；**禁止自行 push**。

## 2. 数据库规范（硬约束）

- **表名**：小写下划线 + 复数，**不用 `t_` 前缀**。独立实体裸命名（`users`、`goods`、`orders`、`carts`、`addresses`、`categories`、`banners`）；子表带父表前缀（`goods_images`、`goods_skus`、`order_items`、`user_coupons`）。
- **实体类名** = 表名去前缀转单数驼峰：`GoodsSku` ↔ `goods_skus`、`UserCoupon` ↔ `user_coupons`。
- **主键**：`id BIGINT AUTO_INCREMENT`。
- **公共审计字段（每张业务表必带）**：`create_time` / `update_time` / `created_by` / `updated_by` / `deleted`（TINYINT，0 未删除 1 已删除）。由 `AuditMetaObjectHandler` 填充，实体加 `@TableLogic`；业务代码禁止手写 `set deleted = 1`。
- **注释**：每张表、每个字段必须有中文 `COMMENT`；实体与 DTO 字段必须有 `@Schema(description = "中文说明")`，写清枚举取值。实体字段的描述直接取 `schema.sql` 的 `COMMENT`（含审计字段），改一边必须同步改另一边，别自己另起一套说法。
- **索引**：`idx_列名`；唯一键 `uk_列名`。
- **取值口径**：是否类字段一律 `1`=是 / `0`=否，禁止 Y/N、true/false。
- **时间**一律 `DATETIME`，不用 `TIMESTAMP`；输出格式 `yyyy-MM-dd HH:mm:ss`。
- **金额口径（本项目特例）**：全库 `INT` 存「分」，不用 `DECIMAL` 元——前端 `src/api/types.ts` 与 README 已约定整数分传输、禁止浮点。展示层用 `utils/format` 转一次，后端不要改回 DECIMAL。
- **脚本**：`backend/mall-server/src/main/resources/db/schema.sql` 用 `CREATE TABLE IF NOT EXISTS`；`data.sql` 用 `INSERT IGNORE` + 固定 id，**新增种子前确认 id 不撞号**（撞号会被静默跳过）。

## 3. 后端规范（`com.mall`）

- 包结构：`common`（Result / PageResult / ErrorCode / BusinessException / GlobalExceptionHandler）、`config`、`security`（JwtUtil / AuthInterceptor / UserContext）、`controller`、`service`、`mapper`、`entity`、`dto`。
- **`mall-logistics` 模块边界**：物流域代码只放这里（`com.mall.express`），两个服务依赖它、不复制实现。它不认识订单实体、不注入 `OrderMapper`，入参统一用 `com.mall.dto.order.OrderShipment`；订单归属校验与读取留在订单域（`OrderService.shipment` / `AdminOrderService.shipment`）。改这块保持「可拆成独立服务」的形态：接口 + DTO 契约，别塞回 `mall-common` 或 `mall-server`。
- **service 按业务域分子包，接口 + 实现两层**：接口在 `com.mall.service.<域>`（`auth` / `user` / `goods` / `cart` / `order` / `pay` / `catalog` / `system` / `audit` / `storage`），实现类在 `com.mall.service.<域>.impl.XxxServiceImpl`，`@Service` / `@Transactional` 只打在实现类上。Controller 与跨域调用一律按**接口**注入，不要 import `impl` 包。
- 接口级权限走自研注解：controller（方法或类）标 `@RequirePerm("mall:goods")`，多码 `@RequirePerm({"mall:goods", "mall:banner"})`（任一命中即通过），由 `AdminPermInterceptor` 判定（权限码来源 `sys_menus.perm`，超管 `*` 直接放行）。**不要引 Spring Security，也不要写 SpEL 调 bean 的 `@PreAuthorize`**；忘标注解会被 `AdminPermCoverageCheck` 在启动时拦下。
- 管理端口令摘要集中在 `com.mall.service.auth.PasswordHasher`（`hash` / `verify`），登录校验与账号维护共用，不要各自复制一份。
- 分层：`controller` 只做参数接收 + `@Valid` 校验 + 返回 `Result<T>`，业务逻辑全在 `service`；`mapper` 继承 `BaseMapper<T>`，复杂 SQL 用注解或 XML，禁止在实体写 SQL；`dto` 出参 `XxxVO`、入参 `XxxReq`，**不复用 entity 对外**。
- **接口出入参禁止 `Map`**，字段名与前端已有 JSON key 保持一致（如 `cover`、`payAmount`、`createdAt`）。
- **统一返回**：`Result<T>`，`code == 0` 成功；鉴权失败必须回**真实 HTTP 401**（前端 `utils/request.ts` 依赖 401 清 token 跳登录），业务错误回 HTTP 200 + 非 0 code。
- **分页（本项目特例）**：`PageResult<T>` 字段为 `total / page / pageSize / list`，与前端契约一致；不要改成 `size / records`。请求参数 `page`（默认 1）、`pageSize`（默认 10）。
- 校验用 `@Valid` + `jakarta.validation`；业务异常抛 `BusinessException(ErrorCode.XXX)`；错误码集中在 `ErrorCode`，段位：1xxx 用户、2xxx 商品、3xxx 订单、4xxx 支付。
- 认证：`AuthInterceptor` 校验 `Authorization: Bearer`，注入 `UserContext`；业务取当前用户用 `UserContext.requireUserId()`。
- **关键业务规则（不许绕过）**：
  - 订单状态机 `unpaid → paid → shipped → completed`，`unpaid → closed`；状态只能经 service 状态判断修改，禁止任何地方直接写 `status`。状态码统一取 `com.mall.common.enums` 下的 `OrderStatus` / `AfterSaleStatus` / `CouponStatus` / `PointsLogType`（`getCode()`），业务代码不许再出现 `"paid"` 这类字面量；只有 mapper XML 的 SQL 比较可以留字面量。
  - 支付结果**以微信回调为准**：`/pay/notify` 必须验签 + 解密，按 `out_trade_no` 幂等（重复通知直接返回成功），订单置为已支付只发生在这里。
  - 金额与库存**服务端算**：下单按库中价格重算，前端传的金额只作校验；扣库存放事务内并校验余量。
  - **微信能力必须真实**：凭证从环境变量读取；未配置时返回明确错误码（如 `PAY_NOT_CONFIGURED`），**禁止伪造成功**。
- 账号归一：小程序 `openid_mp`、公众号 `openid_h5` 分开存，靠 `unionid` 映射到同一 `users` 记录；两端应用须绑同一开放平台账号。
- 自定义 SQL 参数化 `#{}`；禁止 `System.out`，统一 SLF4J。

## 4. 前端规范（uni-app + Vue3 + TS）

- 一律 `<script setup>` + 组合式 API，TS 严格模式，禁 Options API。
- **业务代码只调 `src/platform`**，不许直接写 `uni.login` / `uni.requestPayment` / `window.location`；平台差异只出现在 `platform/mp-weixin.ts` 与 `platform/h5.ts`。
- **金额一律「分」传输**，展示用 `utils/format`，业务层禁止浮点运算。
- 单位统一 `rpx`；H5 宽屏靠 `pages.json` 的 `rpxCalcMaxDeviceWidth / rpxCalcBaseDeviceWidth = 750` + `styles/common.scss` 的 750px 居中容器，**不要为此改写 px**。
- JS 里算尺寸用 `uni.upx2px()`，禁止用 `window.innerWidth` 推算；canvas 按 `devicePixelRatio` 处理。
- 小程序分享必须在页面内声明 `onShareAppMessage` / `onShareTimeline`，`platform.share()` 在小程序端拿不到该能力。
- 请求统一走 `utils/request.ts` 的 `http`，模块接口集中在 `src/api/`，页面内禁止散写 URL；`v-for` 必须 `:key`。
- 分包：主包只放 tabBar 四页，商品/订单/用户放 `pagesGoods` / `pagesOrder` / `pagesUser`，注意主包 2MB 限制。
- 登录态与购物车用 Pinia（`stores/`）；token 由 `utils/auth` 统一存取。

## 5. 改完自检

- 后端：`mvn -q -DskipTests package          # 父工程一次构建全部模块` 通过；涉及建表/种子需重启后端确认数据到位（`SHOW TABLES` + 行数）。
- 前端：`npm run type-check` 与 `npm run build:h5` 通过。
- 小程序端：`npm run dev:mp-weixin` 产物能在微信开发者工具打开，`manifest.json` 的 `mp-weixin.appid` 已填。
- 新增/改动接口必须同步 `src/api/*.ts` 与 `src/api/types.ts`，路径与字段名两端对齐。

## 6. 管理后台前端约定（`admin/`）

- **列表页一律用 `DataTable`**（`components/DataTable.vue`，`columns` 配置驱动），不散写原生 `el-table`；树形表格（菜单管理）是例外，直接用 `el-table` 的 `row-key + children`。其余类型化细节见 `components/table.types.ts`。
- **弹窗一律用 `BaseDialog`**（`components/BaseDialog.vue`），不散写 `el-dialog`。点「确定」只触发 `confirm`、**不自动关闭**，由调用方保存成功后置 `v-model=false`，配合 `:confirm-loading` 防重复提交。
- **操作列一律用 `TableAction`**（图标按钮 + tooltip，不写文字标签），颜色语义：编辑/查看 `primary`、条件性操作 `warning`、发布/接单 `success`、删除/驳回 `danger`；操作列 `align="center"`，宽按图标数收敛（2 个约 110、3 个约 140、4 个约 180）。
- 列对齐：文本左、数字/金额/时长右、短状态标签居中、操作列居中。
- 分页档位统一引用 `PAGE_SIZES = [10, 20, 50, 100]` 与 `DEFAULT_PAGE_SIZE = 10`（`utils/constants.ts`），禁止写死。
- **是否类开关绑数字 `1/0`**（`:active-value="1" :inactive-value="0"`），不绑 `true/false`，也不绑字典字符串。
- 按钮级权限优先用 `v-if="auth.hasPerm('权限码')"`；`v-permission` 指令只在 `mounted` 时移除元素，权限变化后不会"复活"，因此只适合静态按钮（现存 `AuditList.vue` 的清理按钮）。

## 7. 管理端服务（`mall-admin-server`）

系统管理五张表统一 `sys_` 前缀：`sys_admins`、`sys_menus`（权限码存 `perm`）、`sys_roles`、`sys_admin_roles`（账号↔角色）、`sys_role_menus`（角色↔菜单）。页面在 `admin/src/views/system/{adminAccount,adminMenu,role}`，接口全在 `mall-admin-server`。

- 鉴权：`sys_admins` + `scope=admin` 的 JWT，只认 `/api/admin/**`；C 端 token 与管理端 token 不能互用（`AuthInterceptor` 会拒绝 `scope=admin` 的凭证）。手工改库时口令必须是 PBKDF2（`迭代$盐$摘要`，Base64，统一走 `PasswordHasher`），别写明文。
- 接口：账号 `GET/POST /api/admin/accounts`、`PUT/DELETE /api/admin/accounts/{id}`（含 `roleIds`）；菜单 `GET /api/admin/menus/tree`（含停用）+ `POST/PUT/DELETE /api/admin/menus`；角色 `GET/POST /api/admin/roles`、`PUT/DELETE /api/admin/roles/{id}`、`GET/PUT /api/admin/roles/{id}/menus`（覆盖式授权）。
- 权限链路：账号无角色 = 超级管理员（`*`，菜单不过滤）；有角色时 `/api/admin/menus` 只返回授权菜单并集（含祖先），`permissions` 是这些菜单 `perm` 的汇总。
- 接口级权限是自研的（**不引 Spring Security，也不写 SpEL 的 `@PreAuthorize`**）：controller 标 `@RequirePerm`，多个码任一命中即通过，拒绝回 HTTP 403 + 统一结构（前端依赖该文案）。**新增受控接口必须同时给对应菜单配 `perm`**，否则有角色的人永远拿不到权限；确实要公开的接口加进 `AdminPermCoverageCheck` 的 `WHITELIST` 并写理由，漏标注解会在启动时被拦下。
- 权限码与菜单 `perm` 一一对应：`mall:goods` / `mall:category` / `mall:banner` / `system:account` / `system:menu` / `system:role` / `system:audit:view` / `system:login:view`。
- 菜单驱动动态路由：`sys_menus` → `GET /api/admin/menus` → `router/index.ts` 用 `import.meta.glob` 按 `component`（相对 `src/views`）注册。**加页面 = 写 views 文件 + 库里插一行菜单，不用改 router**；图标填 Element Plus 组件名（如 `User`）。`visible=0` 只是从侧栏隐藏，路由照样注册（详情页靠这个）。
- 操作审计与登录日志：`sys_operate_audits`、`sys_login_logs` 两张表**只追加**（无 `update_time/deleted` 列），`platform` 区分 `admin` / `mall`。写入逻辑与实体都在 `mall-common` 的 `audit/`，两个服务共用，别各写一套；匿名请求不记，后台连 GET 也记、C 端只记写操作与登录/支付回调。接口 `/api/admin/audits`（`system:audit:view`，`DELETE /clean` 要 `system:audit:clean`）、`/api/admin/login-logs`（`system:login:view`，另有 `/board`），都支持 `platform` 过滤，**分页参数是 `size`**（不是 `pageSize`）。`system:audit:clean` 没有菜单承载，只有超级管理员能清理。
