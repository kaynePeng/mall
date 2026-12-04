-- ============================================================
-- 种子数据（幂等：INSERT IGNORE + 固定 id，可重复执行不重复插入）
-- 金额单位：分
-- 图片当前用公开图床占位，接入对象存储后替换 cover / url 字段即可
-- ============================================================

INSERT IGNORE INTO categories (id, name, icon, parent_id, sort, status) VALUES
(1, '数码', '💻', 0, 10, 1),
(2, '家居', '🛋', 0, 20, 1),
(3, '服饰', '👕', 0, 30, 1),
(4, '食品', '☕', 0, 40, 1),
(5, '户外', '⛺', 0, 50, 1),
(6, '个护', '🧴', 0, 60, 1),
(7, '耳机音箱', '🎧', 1, 11, 1),
(8, '键盘外设', '⌨️', 1, 12, 1),
(9, '智能穿戴', '⌚', 1, 13, 1),
(10, '咖啡冲饮', '☕', 4, 41, 1),
(11, '厨房小电', '🍳', 2, 21, 1),
(12, '收纳整理', '📦', 2, 22, 1),
(13, '上装', '👕', 3, 31, 1),
(14, '配饰', '🕶', 3, 32, 1),
(15, '露营装备', '🏕', 5, 51, 1),
(16, '香氛个护', '🕯', 6, 61, 1);

INSERT IGNORE INTO banners (id, image, link, sort, status) VALUES
(1, 'https://picsum.photos/seed/mall-banner-a/750/300', '1', 10, 1),
(2, 'https://picsum.photos/seed/mall-banner-b/750/300', '4', 20, 1),
(3, 'https://picsum.photos/seed/mall-banner-c/750/300', '9', 30, 1);

INSERT IGNORE INTO goods (id, category_id, name, subtitle, cover, price, origin_price, sales, tags, detail, sort, status) VALUES
(1, 7, '降噪无线蓝牙耳机 Pro', '主动降噪 42dB，单次续航 8 小时', 'https://picsum.photos/seed/mall-g1/400/400', 39900, 59900, 3821, '包邮,七天无理由', '双麦克风通话降噪，蓝牙 5.3 连接，支持多点连接与佩戴检测。附赠三套耳塞。', 10, 1),
(2, 8, '机械键盘 87 键 矮轴', '铝合金外壳，热插拔轴座', 'https://picsum.photos/seed/mall-g2/400/400', 45900, 52900, 1204, '新品', 'Gasket 结构，双层消音棉，支持有线与 2.4G 双模切换。', 20, 1),
(3, 9, '智能手环 7 代 血氧监测', '14 天续航，50 米防水', 'https://picsum.photos/seed/mall-g3/400/400', 25900, 29900, 9210, '热销', '支持心率、血氧、睡眠与压力监测，内置 100 种运动模式。', 30, 1),
(4, 10, '冷萃咖啡液 30 条装', '中深烘焙，0 糖 0 脂', 'https://picsum.photos/seed/mall-g4/400/400', 8900, 12900, 5620, '包邮', '云南与哥伦比亚拼配豆，冷萃 16 小时，兑水或牛奶 1:4 冲泡。', 40, 1),
(5, 10, '手冲咖啡壶套装', '含滤杯、分享壶与温度计', 'https://picsum.photos/seed/mall-g5/400/400', 19900, 24900, 890, '', '耐热玻璃壶身，锥形滤杯，附带 100 张滤纸与手冲温度计。', 50, 1),
(6, 13, '有机长绒棉 T 恤', '新疆长绒棉，克重 220g', 'https://picsum.photos/seed/mall-g6/400/400', 6900, 9900, 3300, '纯棉', '双股精梳棉，罗纹领口不易变形，水洗预缩处理。', 60, 1),
(7, 14, '真丝遮光眼罩', '双面桑蚕丝，可调节绑带', 'https://picsum.photos/seed/mall-g7/400/400', 4900, 7900, 2100, '', '22 姆米桑蚕丝面料，内层填充记忆棉，遮光不压眼。', 70, 1),
(8, 15, '折叠露营椅 加宽款', '承重 150kg，收纳仅 38cm', 'https://picsum.photos/seed/mall-g8/400/400', 15900, 19900, 760, '户外', '铝合金骨架，牛津布椅面，附赠收纳袋，展开尺寸 52×46×78cm。', 80, 1),
(9, 11, '便携榨汁杯 无线充电', '350ml 随身杯，六叶刀头', 'https://picsum.photos/seed/mall-g9/400/400', 12900, 16900, 4410, '热销', '磁吸无线充电底座，满电可榨 12 杯，杯体可整机水洗。', 90, 1),
(10, 12, '桌面收纳盒 三层', '抽屉式，可自由拼接', 'https://picsum.photos/seed/mall-g10/400/400', 5900, 7900, 1980, '', 'ABS 材质，磨砂表面，单层承重 3kg，适合文具与化妆品收纳。', 100, 1),
(11, 16, '香薰蜡烛 雪松木质调', '大豆蜡，燃烧 45 小时', 'https://picsum.photos/seed/mall-g11/400/400', 7900, 9900, 1340, '新品', '天然大豆蜡与棉芯，前调佛手柑，中调雪松，后调广藿香。', 110, 1),
(12, 11, '空气炸锅 5L 家用', '可视窗口，8 种预设菜单', 'https://picsum.photos/seed/mall-g12/400/400', 32900, 39900, 2870, '包邮,热销', '360° 热风循环，不粘涂层炸篮，可拆洗，功率 1700W。', 120, 1);

-- 每个商品两档规格：标准版 / 升级版（+50 元）
INSERT IGNORE INTO goods_skus (id, goods_id, spec, price, stock, status) VALUES
(101, 1, '标准版', 39900, 88, 1), (102, 1, '升级版', 44900, 36, 1),
(201, 2, '标准版', 45900, 42, 1), (202, 2, '升级版', 50900, 18, 1),
(301, 3, '标准版', 25900, 120, 1), (302, 3, '升级版', 30900, 64, 1),
(401, 4, '30 条装', 8900, 300, 1), (402, 4, '60 条装', 16900, 150, 1),
(501, 5, '基础套装', 19900, 30, 1), (502, 5, '进阶套装', 24900, 12, 1),
(601, 6, 'M 码', 6900, 100, 1), (602, 6, 'L 码', 6900, 80, 1),
(701, 7, '经典款', 4900, 200, 1), (702, 7, '礼盒款', 7900, 60, 1),
(801, 8, '卡其色', 15900, 40, 1), (802, 8, '墨绿色', 15900, 35, 1),
(901, 9, '白色', 12900, 90, 1), (902, 9, '樱花粉', 12900, 70, 1),
(1001, 10, '奶白', 5900, 150, 1), (1002, 10, '雾灰', 5900, 120, 1),
(1101, 11, '180g', 7900, 60, 1), (1102, 11, '380g', 12900, 25, 1),
(1201, 12, '5L 标准', 32900, 50, 1), (1202, 12, '6L 加大', 37900, 20, 1);

-- 商品图集（每个商品两张）
INSERT IGNORE INTO goods_images (id, goods_id, url, sort) VALUES
(1001, 1, 'https://picsum.photos/seed/mall-g1-1/750/750', 10),
(1002, 1, 'https://picsum.photos/seed/mall-g1-2/750/750', 20),
(2001, 2, 'https://picsum.photos/seed/mall-g2-1/750/750', 10),
(2002, 2, 'https://picsum.photos/seed/mall-g2-2/750/750', 20),
(3001, 3, 'https://picsum.photos/seed/mall-g3-1/750/750', 10),
(3002, 3, 'https://picsum.photos/seed/mall-g3-2/750/750', 20),
(4001, 4, 'https://picsum.photos/seed/mall-g4-1/750/750', 10),
(4002, 4, 'https://picsum.photos/seed/mall-g4-2/750/750', 20),
(5001, 5, 'https://picsum.photos/seed/mall-g5-1/750/750', 10),
(5002, 5, 'https://picsum.photos/seed/mall-g5-2/750/750', 20),
(6001, 6, 'https://picsum.photos/seed/mall-g6-1/750/750', 10),
(6002, 6, 'https://picsum.photos/seed/mall-g6-2/750/750', 20),
(7001, 7, 'https://picsum.photos/seed/mall-g7-1/750/750', 10),
(7002, 7, 'https://picsum.photos/seed/mall-g7-2/750/750', 20),
(8001, 8, 'https://picsum.photos/seed/mall-g8-1/750/750', 10),
(8002, 8, 'https://picsum.photos/seed/mall-g8-2/750/750', 20),
(9001, 9, 'https://picsum.photos/seed/mall-g9-1/750/750', 10),
(9002, 9, 'https://picsum.photos/seed/mall-g9-2/750/750', 20),
(10001, 10, 'https://picsum.photos/seed/mall-g10-1/750/750', 10),
(10002, 10, 'https://picsum.photos/seed/mall-g10-2/750/750', 20),
(11001, 11, 'https://picsum.photos/seed/mall-g11-1/750/750', 10),
(11002, 11, 'https://picsum.photos/seed/mall-g11-2/750/750', 20),
(12001, 12, 'https://picsum.photos/seed/mall-g12-1/750/750', 10),
(12002, 12, 'https://picsum.photos/seed/mall-g12-2/750/750', 20);

-- 管理后台菜单：改这里即改侧栏与路由，无需动前端 router
INSERT IGNORE INTO sys_menus (id, parent_id, title, path, component, icon, sort, status) VALUES
(1, 0, '商品管理', '/goods', 'Goods', 'ShoppingBag', 10, 1),
(2, 0, '分类管理', '/category', 'Category', 'Grid', 20, 1),
(3, 0, '首页轮播', '/banner', 'Banner', 'Picture', 30, 1),
(4, 0, '系统管理', '/system', NULL, 'Setting', 40, 1),
(5, 4, '管理员账号', '/system/adminAccount', 'system/adminAccount/index', 'User', 41, 1),
(6, 4, '菜单管理', '/system/adminMenu', 'system/adminMenu/index', 'Menu', 42, 1);

-- 商城管理 → 订单 / 售后（V1.0 交易闭环）
INSERT IGNORE INTO sys_menus (id, parent_id, title, path, component, icon, perm, visible, sort, status) VALUES
(7, 0, '订单管理', '/order', 'Order', 'Tickets', 'mall:order', 1, 15, 1),
(8, 0, '售后管理', '/after-sale', 'AfterSale', 'RefreshLeft', 'mall:after-sale', 1, 17, 1);

-- 经营看板 / 会员 / 优惠券 / 评价
INSERT IGNORE INTO sys_menus (id, parent_id, title, path, component, icon, perm, visible, sort, status) VALUES
(14, 0, '经营看板', '/dashboard', 'Dashboard', 'DataLine', 'mall:dashboard', 1, 5, 1),
(11, 0, '会员管理', '/member', 'Member', 'UserFilled', 'mall:member', 1, 12, 1),
(15, 0, '优惠券', '/coupon', 'Coupon', 'Discount', 'mall:coupon', 1, 25, 1),
(16, 0, '评价管理', '/review', 'Review', 'ChatDotRound', 'mall:review', 1, 18, 1);

INSERT IGNORE INTO sys_menus (id, parent_id, title, path, component, icon, sort, status, perm) VALUES
(9, 4, '角色权限', '/system/role', 'system/role/index', 'Lock', 43, 1, 'system:role');

-- 已有种子行的 perm 用 UPDATE 补齐（INSERT IGNORE 不会更新已存在行）
UPDATE sys_menus SET perm = 'system:account' WHERE id = 5 AND perm IS NULL;
UPDATE sys_menus SET perm = 'system:menu' WHERE id = 6 AND perm IS NULL;
UPDATE sys_menus SET perm = 'mall:goods' WHERE id = 1 AND perm IS NULL;
UPDATE sys_menus SET perm = 'mall:category' WHERE id = 2 AND perm IS NULL;
UPDATE sys_menus SET perm = 'mall:banner' WHERE id = 3 AND perm IS NULL;






-- 系统管理 → 操作审计 / 登录日志（操作详情是纯详情页：不建菜单，路由在 admin/src/router 静态注册）
INSERT IGNORE INTO sys_menus (id, parent_id, title, path, component, icon, perm, visible, sort, status) VALUES
 (10, 4, '操作审计', '/system/log/auditList',   'system/log/AuditList',     'Monitor',     'system:audit:view', 1, 50, 1),
 (12, 4, '登录日志', '/system/log/loginLogList', 'system/log/LoginLogList', 'Clock',       'system:login:view', 1, 52, 1),
 (13, 4, '登录日志看板', '/system/log/loginLogBoard', 'system/log/LoginLogBoard', 'TrendCharts', 'system:login:view', 1, 53, 1);
