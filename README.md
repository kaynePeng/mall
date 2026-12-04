# 商城（uni-app + Vue 3 + TypeScript）

一套代码同时产出 **微信小程序** 和 **H5**，包含商城的主链路骨架：商品列表 → 商品详情 → 加购 → 确认订单 → 支付 → 订单列表。

## 技术栈

- uni-app（Vue 3 编译版）+ Vite 5
- Vue 3 组合式 API + `<script setup>`
- TypeScript（严格模式）
- Pinia 状态管理
- SCSS，单位统一用 `rpx`

## 常用命令

```bash
cd frontend
npm install

npm run dev:h5          # H5 开发，http://localhost:5174
npm run dev:mp-weixin   # 产出 dist/dev/mp-weixin，用微信开发者工具打开
npm run build:h5
npm run build:mp-weixin # 产出 dist/build/mp-weixin
npm run type-check      # vue-tsc 类型检查
```

> 仓库根目录分 `frontend/`（uni-app 前端）与 `backend/`（Spring Boot 后端），前端所有命令都在 `frontend/` 下执行。
> H5 开发端口固定 `5174`（`vite.config.ts` 里 `strictPort`），`/api` 原样代理到 `http://127.0.0.1:8080`；管理后台 `5175` 的 `/api` 代理到 `http://127.0.0.1:8081`。

## tabBar 图标

图标就是 `src/static/tabbar/` 里这 8 张成品 PNG，**没有构建脚本、没有矢量源**，这些文件本身就是唯一真相：

| 文件 | 用途 |
| --- | --- |
| `home.png` / `home-active.png` | 首页 |
| `category.png` / `category-active.png` | 分类 |
| `cart.png` / `cart-active.png` | 购物车 |
| `user.png` / `user-active.png` | 我的 |

替换图标只需要**覆盖同名文件**，不要改 `pages.json` 里的路径：

- 尺寸 `81×81`，透明底 PNG（微信原生 tabBar 只吃 png/jpg，不认 svg）
- `xxx.png` = 未选中，单色线稿 `#8A8F99`、描边约 6px
- `xxx-active.png` = 选中，品牌色 `#FF327E` 实心
- 两个色值必须和 `src/pages.json` 的 `tabBar.color` / `selectedColor` 一致，否则文字和图标会对不上色

**为什么不用样式控制选中态**：微信小程序的原生 tabBar 由客户端渲染，不在 webview 的 DOM 里，页面 CSS 碰不到；它的配置项里图标只有 `iconPath` / `selectedIconPath` 两个静态图片路径，没有「按状态应用样式」这个维度。所以「选中变红」在原生模式下只能靠换一张图，两套图是平台约束，不是偷懒。真要用 CSS 控制，得切自定义 tabBar（`"custom": true` + 自定义组件），代价是四个 tab 页都要在 `onShow` 里同步选中态、自己处理底部安全区，H5 端也得跟着一起改。

## 目录结构

```
mall/
├── frontend/          # uni-app 前端（小程序 + H5），端口 5174
├── admin/             # 管理后台前端（Vue3 + Element Plus），端口 5175
└── backend/           # Maven 父工程
    ├── mall-common/       # 公共层：Result/异常、entity、mapper、JWT 鉴权、通用配置
    ├── mall-server/       # 商城服务（8080，负责建表与种子）
    └── mall-admin-server/ # 管理后台服务（8081，/api/admin/**）
```

前端 `frontend/src/`：
├── api/            # 接口层，按业务域拆分（goods / cart / order / user / pay）
├── components/     # 通用组件（NavBar / PriceTag / GoodsCard / EmptyState）
├── config/         # 环境配置（BASE_URL 等）
├── pages/          # 主包：首页 / 分类 / 购物车 / 我的（tabBar 四个页面）
├── pagesGoods/     # 分包：商品列表 / 详情 / 搜索
├── pagesOrder/     # 分包：确认订单 / 订单列表 / 订单详情 / 售后
├── pagesUser/      # 分包：登录 / 地址 / 优惠券 / 收藏
├── platform/       # ★ 多端差异隔离层（登录、支付、分享）
├── stores/         # Pinia
├── styles/         # 全局样式
├── utils/          # request / auth / format / ui / promisify
├── pages.json      # 页面与分包配置
└── manifest.json   # 小程序 / H5 平台配置
```

## H5 宽屏适配

小程序里 1rpx 随屏幕宽度缩放是合理的；H5 在 PC 或宽屏上如果照搬，整页会被等比放大。这套骨架做了两层处理：

**1. 页面容器限宽居中**（`src/styles/common.scss` 的 `#ifdef H5` 块）

```scss
#app, uni-app, uni-page, uni-page-wrapper, uni-page-body {
  width: 100%;
  max-width: 750px;
  margin-left: auto;
  margin-right: auto;
}
```

宽屏时两侧留出 `#eceef1` 底色，中间是 750px 的“手机画布”，带一圈轻投影。

**2. 修正 rpx 换算基准**（`src/pages.json` → `globalStyle`，仅 H5 生效）

```json
// #ifdef H5
"rpxCalcMaxDeviceWidth": 750,
"rpxCalcBaseDeviceWidth": 750
// #endif
```

uni-app H5 的 rpx 本质是 rem（`html { font-size: 设备宽度/23.4375 }`）。默认 `maxDeviceWidth=960 / baseDeviceWidth=375`，意思是屏幕超过 960 就按 375 计算——于是宽屏上内容只有 375px 宽，和 750px 容器对不上，会出现大片空白或横向溢出。改成两者都 750 后：**窄屏按真实宽度缩，宽屏固定 1rpx = 1px，750rpx 正好铺满 750px 容器。**

**3. 固定定位元素单独拉回容器**

`position: fixed` 的元素相对视口定位，会无视 `#app` 的 max-width。所以 `common.scss` 里对 `.navbar`、`.footer`、`.actions`、`.add`、`uni-page-head`、`.uni-page-head`、`uni-tabbar`、`.uni-tabbar` 统一加了 `left/right: 0 + margin: auto + max-width: 750px`，宽屏下导航栏和 tabBar 会和内容对齐。**新增全宽固定底栏时，记得把类名加进这份清单。**

验证截图见 `docs/screenshots/`：1440px 宽屏、带 H5 导航栏的子页面、390px 窄屏各一张。

## 多端约定（重要）

1. **业务代码只调 `platform`**，不要直接写 `uni.login`、`uni.requestPayment`、`window.location`。
   平台实现在 `src/platform/mp-weixin.ts` 和 `src/platform/h5.ts`，由 `src/platform/index.ts` 按
   `process.env.UNI_PLATFORM` 选择，构建时会被常量折叠掉另一端。

2. **金额一律用「分」传输**，展示层用 `utils/format` 转换，禁止浮点运算。

3. **小程序端的接口域名**必须在小程序后台「开发设置 → 服务器域名」里配置（HTTPS）。
   H5 端开发期走 Vite 代理 `/api`，生产走同域网关或 CORS 域名。

4. **登录账号必须归一**：小程序 `code2Session` 拿到 openid，H5 公众号授权拿到另一个 openid，
   服务端要用 unionid 或手机号把两端映射到同一个用户，否则用户在两端是两个人。

5. **分享**：小程序端只能通过页面的 `onShareAppMessage` / `onShareTimeline`，
   通用 `platform.share()` 在 H5 端用 `navigator.share` 或复制链接。

## 微信内 H5 支付注意事项

- H5 支付需要在微信商户平台单独开通「H5 支付」，且支付域名要报备。
- 微信内 H5 拉起支付依赖 `mweb_url`，`platform/h5.ts` 已做跳转；若后端返回的 `mweb_url` 为空，
  说明该商户号未开通 H5 支付，此时应引导用户跳转小程序下单。
- 支付结果以 **服务端回调** 为准，前端只负责拉起和轮询查询，不要在客户端判断成功。

## 环境变量

`.env.development` / `.env.production`：

```
VITE_API_BASE=...        # 小程序端请求域名
VITE_H5_API_BASE=...     # H5 端请求前缀（默认 /api，走代理）
VITE_WX_APPID=...        # 公众号 AppID，H5 网页授权用
```

## 待接入（骨架里的 TODO）

- [ ] 服务端接口（当前所有接口按 RESTful 约定占位，返回结构 `{ code, message, data }`）
- [ ] H5 端手机号验证码登录（非微信环境）
- [ ] 优惠券选择与抵扣
- [ ] 售后申请接口 `/after-sale/apply`
- [ ] 商品详情富文本渲染（`rich-text`）
- [ ] 埋点与错误上报

