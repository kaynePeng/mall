-- ============================================================
-- 商城库表结构（幂等：CREATE TABLE IF NOT EXISTS，可重复执行）
-- 规范遵循 AGENTS.md §2：
--   小写下划线 + 复数，不用 t_ 前缀；独立实体裸命名，子表带父表前缀
--   每张业务表必带 create_time / update_time / created_by / updated_by / deleted
--   每张表每个字段写中文 COMMENT；索引 idx_列名、唯一键 uk_列名
--   是否类字段 1=是 0=否；deleted 0=未删除 1=已删除
-- 金额口径：全库用 INT 存「分」，与前端 src/api/types.ts 的 number 分一致，
--          不采用 DECIMAL 元（避免前后端单位换算，也避免浮点误差）
-- ============================================================

CREATE TABLE IF NOT EXISTS users (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    unionid     VARCHAR(64)  DEFAULT NULL COMMENT '微信开放平台 unionid，小程序与公众号两端账号归一',
    openid_mp   VARCHAR(64)  DEFAULT NULL COMMENT '小程序 openid',
    openid_h5   VARCHAR(64)  DEFAULT NULL COMMENT '公众号 openid',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    nickname    VARCHAR(64)  DEFAULT NULL COMMENT '昵称',
    avatar      VARCHAR(512) DEFAULT NULL COMMENT '头像地址',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 正常 0 停用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32)  DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32)  DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_unionid (unionid),
    KEY idx_openid_mp (openid_mp),
    KEY idx_openid_h5 (openid_h5),
    KEY idx_phone (phone)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户';

CREATE TABLE IF NOT EXISTS categories (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    name        VARCHAR(32)  NOT NULL COMMENT '分类名',
    icon        VARCHAR(512) DEFAULT NULL COMMENT '分类图标',
    parent_id   BIGINT       NOT NULL DEFAULT 0 COMMENT '父分类 id，0 为一级分类',
    sort        INT          NOT NULL DEFAULT 0 COMMENT '排序号，越小越靠前',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 启用 0 停用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32)  DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32)  DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_sort (sort)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品分类';

CREATE TABLE IF NOT EXISTS banners (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    image       VARCHAR(512) NOT NULL COMMENT '轮播图地址',
    link        VARCHAR(128) DEFAULT NULL COMMENT '点击跳转的商品 id',
    sort        INT          NOT NULL DEFAULT 0 COMMENT '排序号，越小越靠前',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 启用 0 停用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32)  DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32)  DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_sort (sort)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '首页轮播图';

CREATE TABLE IF NOT EXISTS goods (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    category_id  BIGINT       NOT NULL COMMENT '所属分类 id',
    name         VARCHAR(128) NOT NULL COMMENT '商品名称',
    subtitle     VARCHAR(255) DEFAULT NULL COMMENT '卖点副标题',
    cover        VARCHAR(512) NOT NULL COMMENT '封面图地址',
    video_url    VARCHAR(512) DEFAULT NULL COMMENT '主视频地址，为空表示无视频',
    price        INT          NOT NULL COMMENT '展示价（分）',
    origin_price INT          DEFAULT NULL COMMENT '划线价（分）',
    sales        INT          NOT NULL DEFAULT 0 COMMENT '已售数量',
    tags         VARCHAR(255) DEFAULT NULL COMMENT '标签，英文逗号分隔',
    detail       TEXT         COMMENT '详情富文本',
    sort         INT          NOT NULL DEFAULT 0 COMMENT '排序号，越小越靠前',
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 上架 0 下架',
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by   VARCHAR(32)  DEFAULT NULL COMMENT '创建人',
    updated_by   VARCHAR(32)  DEFAULT NULL COMMENT '修改人',
    deleted      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_category_id (category_id),
    KEY idx_status (status),
    KEY idx_sort (sort)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品';

CREATE TABLE IF NOT EXISTS goods_images (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    goods_id    BIGINT       NOT NULL COMMENT '所属商品 id',
    url         VARCHAR(512) NOT NULL COMMENT '图片地址',
    sort        INT          NOT NULL DEFAULT 0 COMMENT '排序号，越小越靠前',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32)  DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32)  DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_goods_id (goods_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品图集';

CREATE TABLE IF NOT EXISTS goods_skus (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    goods_id    BIGINT      NOT NULL COMMENT '所属商品 id',
    spec        VARCHAR(64) NOT NULL COMMENT '规格名称',
    price       INT         NOT NULL COMMENT '该规格单价（分）',
    stock       INT         NOT NULL DEFAULT 0 COMMENT '库存数量',
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1 启用 0 停用',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_goods_id (goods_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品规格';

CREATE TABLE IF NOT EXISTS carts (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT   NOT NULL COMMENT '所属用户 id',
    goods_id    BIGINT   NOT NULL COMMENT '商品 id',
    sku_id      BIGINT   DEFAULT NULL COMMENT '规格 id',
    quantity    INT      NOT NULL DEFAULT 1 COMMENT '数量',
    checked     TINYINT  NOT NULL DEFAULT 1 COMMENT '是否勾选：1 是 0 否',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT  NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_goods_sku (user_id, goods_id, sku_id),
    KEY idx_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '购物车';

CREATE TABLE IF NOT EXISTS addresses (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT       NOT NULL COMMENT '所属用户 id',
    name        VARCHAR(32)  NOT NULL COMMENT '收货人',
    phone       VARCHAR(20)  NOT NULL COMMENT '联系电话',
    province    VARCHAR(32)  NOT NULL COMMENT '省',
    city        VARCHAR(32)  NOT NULL COMMENT '市',
    district    VARCHAR(32)  NOT NULL COMMENT '区/县',
    detail      VARCHAR(255) NOT NULL COMMENT '详细地址',
    is_default  TINYINT      NOT NULL DEFAULT 0 COMMENT '是否默认：1 是 0 否',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32)  DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32)  DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '收货地址';

CREATE TABLE IF NOT EXISTS coupon_templates (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    title       VARCHAR(64) NOT NULL COMMENT '券名称',
    discount    INT         NOT NULL COMMENT '抵扣金额（分）',
    threshold   INT         NOT NULL DEFAULT 0 COMMENT '使用门槛（分），0 表示无门槛',
    total_qty   INT         NOT NULL DEFAULT 0 COMMENT '发放总量（张），0 表示不限',
    per_user_limit INT      NOT NULL DEFAULT 1 COMMENT '每人限领张数，默认 1',
    start_time  DATETIME    NOT NULL COMMENT '生效时间',
    end_time    DATETIME    NOT NULL COMMENT '失效时间',
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1 启用 0 停用',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '优惠券模板';

-- 老库补列：上面的 CREATE TABLE IF NOT EXISTS 不会给已存在的表加列，这里幂等补齐发放总量
SET @coupon_total_qty_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'coupon_templates' AND COLUMN_NAME = 'total_qty') = 0,
    'ALTER TABLE coupon_templates ADD COLUMN total_qty INT NOT NULL DEFAULT 0 COMMENT ''发放总量（张），0 表示不限'' AFTER threshold',
    'SELECT 1');
PREPARE coupon_total_qty_stmt FROM @coupon_total_qty_ddl;
EXECUTE coupon_total_qty_stmt;
DEALLOCATE PREPARE coupon_total_qty_stmt;

-- 老库补列：每人限领张数
SET @coupon_user_limit_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'coupon_templates' AND COLUMN_NAME = 'per_user_limit') = 0,
    'ALTER TABLE coupon_templates ADD COLUMN per_user_limit INT NOT NULL DEFAULT 1 COMMENT ''每人限领张数，默认 1'' AFTER total_qty',
    'SELECT 1');
PREPARE coupon_user_limit_stmt FROM @coupon_user_limit_ddl;
EXECUTE coupon_user_limit_stmt;
DEALLOCATE PREPARE coupon_user_limit_stmt;

CREATE TABLE IF NOT EXISTS user_coupons (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    template_id BIGINT      DEFAULT NULL COMMENT '券模板 id，后台发放时写入',
    user_id     BIGINT      NOT NULL COMMENT '所属用户 id',
    title       VARCHAR(64) NOT NULL COMMENT '券名称',
    discount    INT         NOT NULL COMMENT '抵扣金额（分）',
    threshold   INT         NOT NULL DEFAULT 0 COMMENT '使用门槛（分），0 表示无门槛',
    start_time  DATETIME    NOT NULL COMMENT '生效时间',
    end_time    DATETIME    NOT NULL COMMENT '失效时间',
    status      VARCHAR(16) NOT NULL DEFAULT 'valid' COMMENT '状态：valid 可用 used 已用 expired 已过期',
    order_id    BIGINT      DEFAULT NULL COMMENT '核销订单 id',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户优惠券';

CREATE TABLE IF NOT EXISTS orders (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_no        VARCHAR(32)  NOT NULL COMMENT '业务单号，支付回调以此为幂等键',
    user_id         BIGINT       NOT NULL COMMENT '下单用户 id',
    status          VARCHAR(16)  NOT NULL DEFAULT 'unpaid' COMMENT '状态：unpaid 待付款 paid 已付款 shipped 已发货 completed 已完成 closed 已关闭',
    total_amount    INT          NOT NULL COMMENT '商品总额（分）',
    discount_amount INT          NOT NULL DEFAULT 0 COMMENT '优惠金额（分）',
    freight_amount  INT          NOT NULL DEFAULT 0 COMMENT '运费（分），满额免邮时为 0',
    pay_amount      INT          NOT NULL COMMENT '应付金额（分），含运费',
    refunded_amount INT          NOT NULL DEFAULT 0 COMMENT '已退款金额（分），累计到等于应付即整单退完',
    waived_amount   INT          NOT NULL DEFAULT 0 COMMENT '运营减免金额（分），扣磨损/不退运费时与已退款一起算整单结清',
    receiver_name   VARCHAR(32)  DEFAULT NULL COMMENT '收货人',
    receiver_phone  VARCHAR(20)  DEFAULT NULL COMMENT '收货电话',
    receiver_address VARCHAR(255) DEFAULT NULL COMMENT '收货地址快照',
    remark          VARCHAR(255) DEFAULT NULL COMMENT '买家备注',
    admin_remark    VARCHAR(255) DEFAULT NULL COMMENT '后台备注',
    company         VARCHAR(32)  DEFAULT NULL COMMENT '物流公司',
    tracking_no     VARCHAR(64)  DEFAULT NULL COMMENT '物流单号',
    ship_time       DATETIME     DEFAULT NULL COMMENT '发货时间',
    ship_remark     VARCHAR(255) DEFAULT NULL COMMENT '发货备注',
    transaction_id  VARCHAR(64)  DEFAULT NULL COMMENT '微信支付交易号',
    pay_channel     VARCHAR(16)  DEFAULT NULL COMMENT '支付方式：mp-weixin 微信小程序支付 h5 微信H5支付，未预支付时为空',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    pay_time        DATETIME     DEFAULT NULL COMMENT '支付时间',
    close_time      DATETIME     DEFAULT NULL COMMENT '关闭时间',
    completed_at    DATETIME     DEFAULT NULL COMMENT '完成（确认收货）时间，售后时效以它为准',
    created_by      VARCHAR(32)  DEFAULT NULL COMMENT '创建人',
    updated_by      VARCHAR(32)  DEFAULT NULL COMMENT '修改人',
    deleted         TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user_status (user_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单';

-- 老库补列：确认收货时间（售后 7 天时效判定用，不能用 update_time 近似）
SET @orders_completed_at_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'completed_at') = 0,
    'ALTER TABLE orders ADD COLUMN completed_at DATETIME DEFAULT NULL COMMENT ''完成（确认收货）时间，售后时效以它为准'' AFTER close_time',
    'SELECT 1');
PREPARE orders_completed_at_stmt FROM @orders_completed_at_ddl;
EXECUTE orders_completed_at_stmt;

-- 老库补列：支付方式（预支付时落库，展示只认已支付的订单）
SET @orders_pay_channel_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'pay_channel') = 0,
    'ALTER TABLE orders ADD COLUMN pay_channel VARCHAR(16) DEFAULT NULL COMMENT ''支付方式：mp-weixin 微信小程序支付 h5 微信H5支付，未预支付时为空'' AFTER transaction_id',
    'SELECT 1');
PREPARE orders_pay_channel_stmt FROM @orders_pay_channel_ddl;
EXECUTE orders_pay_channel_stmt;
DEALLOCATE PREPARE orders_completed_at_stmt;

-- 老库补列：订单运费（满额免邮后的实收运费）
SET @orders_freight_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'freight_amount') = 0,
    'ALTER TABLE orders ADD COLUMN freight_amount INT NOT NULL DEFAULT 0 COMMENT ''运费（分），满额免邮时为 0'' AFTER discount_amount',
    'SELECT 1');
PREPARE orders_freight_stmt FROM @orders_freight_ddl;
EXECUTE orders_freight_stmt;
DEALLOCATE PREPARE orders_freight_stmt;

-- 老库补列：订单累计已退金额（部分退款）
SET @orders_refunded_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'refunded_amount') = 0,
    'ALTER TABLE orders ADD COLUMN refunded_amount INT NOT NULL DEFAULT 0 COMMENT ''已退款金额（分），累计到等于应付即整单退完'' AFTER pay_amount',
    'SELECT 1');
PREPARE orders_refunded_stmt FROM @orders_refunded_ddl;
EXECUTE orders_refunded_stmt;
DEALLOCATE PREPARE orders_refunded_stmt;

-- 老库补列：运营减免金额（扣磨损/不退运费），与已退款一起判定整单结清
SET @orders_waived_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'waived_amount') = 0,
    'ALTER TABLE orders ADD COLUMN waived_amount INT NOT NULL DEFAULT 0 COMMENT ''运营减免金额（分），扣磨损/不退运费时与已退款一起算整单结清'' AFTER refunded_amount',
    'SELECT 1');
PREPARE orders_waived_stmt FROM @orders_waived_ddl;
EXECUTE orders_waived_stmt;
DEALLOCATE PREPARE orders_waived_stmt;

-- 售后单：V1.0 只支持整单售后，order_item_id 预留
CREATE TABLE IF NOT EXISTS after_sales (
    id              BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    after_sale_no   VARCHAR(32)  NOT NULL COMMENT '售后单号',
    order_id        BIGINT       NOT NULL COMMENT '关联订单 id',
    order_item_id   BIGINT       DEFAULT NULL COMMENT '关联订单行 id（整单售后为空）',
    user_id         BIGINT       NOT NULL COMMENT '申请人用户 id',
    type            VARCHAR(16)  NOT NULL COMMENT '类型：refund_only 仅退款 / return_refund 退货退款 / exchange 换货',
    reason          VARCHAR(64)  NOT NULL COMMENT '申请原因编码',
    description     VARCHAR(500) DEFAULT NULL COMMENT '补充描述',
    images          VARCHAR(1000) DEFAULT NULL COMMENT '凭证图 URL，逗号分隔',
    amount          INT          NOT NULL COMMENT '申请退款金额（分）',
    status          VARCHAR(16)  NOT NULL COMMENT '状态：pending 待审核 / approved 已通过 / rejected 已拒绝 / returned 已收到退货 / refunding 退款处理中 / refunded 已退款 / exchanged 已换货发出',
    refund_no       VARCHAR(64)  DEFAULT NULL COMMENT '商户退款单号（原路退回时生成）',
    actual_amount   INT          DEFAULT NULL COMMENT '实退金额（分），运营改小时小于申请金额；为空表示按应退全额',
    refund_id       VARCHAR(64)  DEFAULT NULL COMMENT '微信退款单号',
    exchange_company VARCHAR(32) DEFAULT NULL COMMENT '换货物流公司',
    exchange_tracking_no VARCHAR(64) DEFAULT NULL COMMENT '换货物流单号',
    exchange_ship_time DATETIME DEFAULT NULL COMMENT '换货发出时间',
    audit_remark    VARCHAR(255) DEFAULT NULL COMMENT '审核备注',
    audit_time      DATETIME     DEFAULT NULL COMMENT '审核时间',
    return_time     DATETIME     DEFAULT NULL COMMENT '确认收到退货时间',
    refund_time     DATETIME     DEFAULT NULL COMMENT '登记退款时间',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by      VARCHAR(64)  DEFAULT NULL COMMENT '创建人',
    updated_by      VARCHAR(64)  DEFAULT NULL COMMENT '更新人',
    deleted         TINYINT      NOT NULL DEFAULT 0 COMMENT '是否删除：1 是 / 0 否',
    PRIMARY KEY (id),
    UNIQUE KEY uk_after_sale_no (after_sale_no),
    KEY idx_order_id (order_id),
    KEY idx_user_id (user_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '售后单';

-- 老库补列：换货物流（换货类型发出时写入）
SET @as_exchange_company_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'after_sales' AND COLUMN_NAME = 'exchange_company') = 0,
    'ALTER TABLE after_sales ADD COLUMN exchange_company VARCHAR(32) DEFAULT NULL COMMENT ''换货物流公司'' AFTER status',
    'SELECT 1');
PREPARE as_exchange_company_stmt FROM @as_exchange_company_ddl;
EXECUTE as_exchange_company_stmt;
DEALLOCATE PREPARE as_exchange_company_stmt;

SET @as_exchange_tracking_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'after_sales' AND COLUMN_NAME = 'exchange_tracking_no') = 0,
    'ALTER TABLE after_sales ADD COLUMN exchange_tracking_no VARCHAR(64) DEFAULT NULL COMMENT ''换货物流单号'' AFTER exchange_company',
    'SELECT 1');
PREPARE as_exchange_tracking_stmt FROM @as_exchange_tracking_ddl;
EXECUTE as_exchange_tracking_stmt;
DEALLOCATE PREPARE as_exchange_tracking_stmt;

SET @as_exchange_ship_time_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'after_sales' AND COLUMN_NAME = 'exchange_ship_time') = 0,
    'ALTER TABLE after_sales ADD COLUMN exchange_ship_time DATETIME DEFAULT NULL COMMENT ''换货发出时间'' AFTER exchange_tracking_no',
    'SELECT 1');
PREPARE as_exchange_ship_time_stmt FROM @as_exchange_ship_time_ddl;
EXECUTE as_exchange_ship_time_stmt;
DEALLOCATE PREPARE as_exchange_ship_time_stmt;

-- 老库补列：微信退款单号（后台原路退回时写入）
SET @as_refund_no_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'after_sales' AND COLUMN_NAME = 'refund_no') = 0,
    'ALTER TABLE after_sales ADD COLUMN refund_no VARCHAR(64) DEFAULT NULL COMMENT ''商户退款单号'' AFTER status',
    'SELECT 1');
PREPARE as_refund_no_stmt FROM @as_refund_no_ddl;
EXECUTE as_refund_no_stmt;
DEALLOCATE PREPARE as_refund_no_stmt;

SET @as_refund_id_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'after_sales' AND COLUMN_NAME = 'refund_id') = 0,
    'ALTER TABLE after_sales ADD COLUMN refund_id VARCHAR(64) DEFAULT NULL COMMENT ''微信退款单号'' AFTER refund_no',
    'SELECT 1');
PREPARE as_refund_id_stmt FROM @as_refund_id_ddl;
EXECUTE as_refund_id_stmt;
DEALLOCATE PREPARE as_refund_id_stmt;

-- 老库补列：实退金额（运营扣磨损时小于申请金额，回调结算按它入账）
SET @as_actual_amount_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'after_sales' AND COLUMN_NAME = 'actual_amount') = 0,
    'ALTER TABLE after_sales ADD COLUMN actual_amount INT DEFAULT NULL COMMENT ''实退金额（分），运营改小时小于申请金额；为空表示按应退全额'' AFTER refund_id',
    'SELECT 1');
PREPARE as_actual_amount_stmt FROM @as_actual_amount_ddl;
EXECUTE as_actual_amount_stmt;
DEALLOCATE PREPARE as_actual_amount_stmt;

-- 商品收藏
CREATE TABLE IF NOT EXISTS favorites (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT      NOT NULL COMMENT '用户 id',
    goods_id    BIGINT      NOT NULL COMMENT '商品 id',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(64) DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(64) DEFAULT NULL COMMENT '更新人',
    deleted     TINYINT     NOT NULL DEFAULT 0 COMMENT '是否删除：1 是 / 0 否',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_goods (user_id, goods_id),
    KEY idx_user_id (user_id),
    KEY idx_goods_id (goods_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品收藏';

CREATE TABLE IF NOT EXISTS reviews (
    id            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id       BIGINT       NOT NULL COMMENT '评价用户 id',
    order_id      BIGINT       NOT NULL COMMENT '关联订单 id',
    order_item_id BIGINT       NOT NULL COMMENT '关联订单行 id',
    goods_id      BIGINT       NOT NULL COMMENT '商品 id',
    rating        TINYINT      NOT NULL COMMENT '评分 1-5 星',
    content       VARCHAR(500) NOT NULL COMMENT '评价内容',
    images        VARCHAR(1000) DEFAULT NULL COMMENT '晒图 URL，逗号分隔',
    is_anonymous  TINYINT      NOT NULL DEFAULT 0 COMMENT '是否匿名：1 是 0 否',
    reply         VARCHAR(500) DEFAULT NULL COMMENT '商家回复',
    status        TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 显示 0 隐藏',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by    VARCHAR(64)  DEFAULT NULL COMMENT '创建人',
    updated_by    VARCHAR(64)  DEFAULT NULL COMMENT '修改人',
    deleted       TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_item (order_item_id),
    KEY idx_goods_id (goods_id),
    KEY idx_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品评价';

-- 老库补列：匿名评价
SET @review_anonymous_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'reviews' AND COLUMN_NAME = 'is_anonymous') = 0,
    'ALTER TABLE reviews ADD COLUMN is_anonymous TINYINT NOT NULL DEFAULT 0 COMMENT ''是否匿名：1 是 0 否'' AFTER images',
    'SELECT 1');
PREPARE review_anonymous_stmt FROM @review_anonymous_ddl;
EXECUTE review_anonymous_stmt;
DEALLOCATE PREPARE review_anonymous_stmt;

CREATE TABLE IF NOT EXISTS order_items (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_id    BIGINT       NOT NULL COMMENT '所属订单 id',
    goods_id    BIGINT       NOT NULL COMMENT '商品 id',
    sku_id      BIGINT       DEFAULT NULL COMMENT '规格 id',
    goods_name  VARCHAR(128) NOT NULL COMMENT '下单时的商品名称快照',
    sku_spec    VARCHAR(64)  DEFAULT NULL COMMENT '下单时的规格快照',
    cover       VARCHAR(512) DEFAULT NULL COMMENT '下单时的封面快照',
    price       INT          NOT NULL COMMENT '成交单价（分）',
    quantity    INT          NOT NULL COMMENT '数量',
    pay_amount  INT          NOT NULL DEFAULT 0 COMMENT '本行分摊后的实付金额（分），券与积分优惠按行均摊',
    refunded_amount INT      NOT NULL DEFAULT 0 COMMENT '本行已退款金额（分）',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32)  DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32)  DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_order_id (order_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单明细';

-- 老库补列：行级实付分摊与已退金额（部分退款按行算）
SET @order_items_pay_amount_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order_items' AND COLUMN_NAME = 'pay_amount') = 0,
    'ALTER TABLE order_items ADD COLUMN pay_amount INT NOT NULL DEFAULT 0 COMMENT ''本行分摊后的实付金额（分），券与积分优惠按行均摊'' AFTER quantity',
    'SELECT 1');
PREPARE order_items_pay_amount_stmt FROM @order_items_pay_amount_ddl;
EXECUTE order_items_pay_amount_stmt;
DEALLOCATE PREPARE order_items_pay_amount_stmt;

SET @order_items_refunded_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order_items' AND COLUMN_NAME = 'refunded_amount') = 0,
    'ALTER TABLE order_items ADD COLUMN refunded_amount INT NOT NULL DEFAULT 0 COMMENT ''本行已退款金额（分）'' AFTER pay_amount',
    'SELECT 1');
PREPARE order_items_refunded_stmt FROM @order_items_refunded_ddl;
EXECUTE order_items_refunded_stmt;
DEALLOCATE PREPARE order_items_refunded_stmt;

-- 物流轨迹：从快递查询服务拉回来的节点快照，只追加。
-- 唯一键 order_id + trace_time + context 前缀保证重复拉取幂等，写入失败即跳过。
CREATE TABLE IF NOT EXISTS order_traces (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_id    BIGINT       NOT NULL COMMENT '所属订单 id',
    order_no    VARCHAR(32)  NOT NULL COMMENT '业务单号，便于按单排查',
    tracking_no VARCHAR(64)  NOT NULL COMMENT '物流单号',
    state       VARCHAR(16)  NOT NULL COMMENT '节点状态：collected 已揽收 transit 运输中 delivering 派送中 signed 已签收 problem 异常',
    context     VARCHAR(255) NOT NULL COMMENT '轨迹描述（第三方原文）',
    trace_time  DATETIME     NOT NULL COMMENT '节点时间，以快递公司为准',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32)  DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32)  DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_id_time_context (order_id, trace_time, context(64)),
    KEY idx_tracking_no (tracking_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单物流轨迹';

-- 会员成长账户：等级只由累计成长值决定，points_rate 是积分赠送倍率
CREATE TABLE IF NOT EXISTS member_accounts (
    id           BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id      BIGINT   NOT NULL COMMENT '用户 id',
    level        TINYINT  NOT NULL DEFAULT 1 COMMENT '会员等级：1 普通 2 银卡 3 金卡 4 钻石',
    growth_value INT      NOT NULL DEFAULT 0 COMMENT '累计成长值，1 元实付 = 1 成长值',
    create_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by   VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by   VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted      TINYINT  NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_id (user_id),
    KEY idx_level (level)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '会员成长账户';

-- 会员等级规则：等级固定 1~4，门槛/积分倍率/折扣/免邮由后台维护，下单与会员页都读这张表
CREATE TABLE IF NOT EXISTS member_level_rules (
    id               BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    level            TINYINT  NOT NULL COMMENT '等级：1 普通 2 银卡 3 金卡 4 钻石',
    name             VARCHAR(32) NOT NULL COMMENT '等级名称',
    growth_threshold INT      NOT NULL COMMENT '累计成长值门槛，达到即升级',
    points_rate      INT      NOT NULL DEFAULT 100 COMMENT '积分赠送倍率×100：120 即 1.2 倍',
    discount_rate    INT      NOT NULL DEFAULT 100 COMMENT '会员折扣×100：95 即 95 折，100 为原价',
    free_shipping    TINYINT  NOT NULL DEFAULT 0 COMMENT '是否免运费：0 否 1 是',
    benefit_desc     VARCHAR(200) DEFAULT NULL COMMENT '权益文案，仅用于展示',
    create_time      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time      DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by       VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by       VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted          TINYINT  NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_level (level)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '会员等级规则';

-- 老库补列：生日（付费会员生日礼按它触发，为空则不发）
SET @users_birthday_ddl = IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = 'birthday') = 0,
    'ALTER TABLE users ADD COLUMN birthday DATE DEFAULT NULL COMMENT ''生日，用于付费会员生日礼'' AFTER avatar',
    'SELECT 1');
PREPARE users_birthday_stmt FROM @users_birthday_ddl;
EXECUTE users_birthday_stmt;
DEALLOCATE PREPARE users_birthday_stmt;

-- 付费会员套餐：价格与权益全部后台配置，前台下单只认这张表，改价不用发版
CREATE TABLE IF NOT EXISTS member_plans (
    id                    BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    name                  VARCHAR(32)  NOT NULL COMMENT '套餐名称，如月卡/季卡/年卡',
    duration_days         INT          NOT NULL COMMENT '有效期天数，购买后按自然日累加',
    price                 INT          NOT NULL COMMENT '售价（分）',
    free_shipping         TINYINT      NOT NULL DEFAULT 0 COMMENT '是否免运费：0 否 1 是，与等级免邮取或',
    monthly_coupon_count  INT          NOT NULL DEFAULT 0 COMMENT '每月券包张数，0 表示不发',
    monthly_coupon_amount INT          NOT NULL DEFAULT 0 COMMENT '每月券包单张面额（分），0 门槛',
    birthday_coupon_amount INT         NOT NULL DEFAULT 0 COMMENT '生日礼券面额（分），0 表示不送',
    description           VARCHAR(200) DEFAULT NULL COMMENT '权益文案，仅用于展示',
    sort                  INT          NOT NULL DEFAULT 0 COMMENT '排序号，越小越靠前',
    status                TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 上架 0 下架',
    create_time           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by            VARCHAR(32)  DEFAULT NULL COMMENT '创建人',
    updated_by            VARCHAR(32)  DEFAULT NULL COMMENT '修改人',
    deleted               TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '付费会员套餐';

-- 会员卡：一个用户一条，续费只把到期时间往后加，历史购买记录在 member_orders
CREATE TABLE IF NOT EXISTS member_subscriptions (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT      NOT NULL COMMENT '用户 id',
    plan_id     BIGINT      NOT NULL COMMENT '当前套餐 id',
    plan_name   VARCHAR(32) NOT NULL COMMENT '套餐名称快照',
    start_time  DATETIME    NOT NULL COMMENT '生效时间',
    end_time    DATETIME    NOT NULL COMMENT '到期时间',
    status      VARCHAR(16) NOT NULL DEFAULT 'active' COMMENT '状态：active 生效 / expired 已过期',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_id (user_id),
    KEY idx_status (status),
    KEY idx_end_time (end_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '会员卡订阅';

-- 会员卡购买订单：支付结果以微信回调为准，paid 之后才开通/续期
CREATE TABLE IF NOT EXISTS member_orders (
    id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_no       VARCHAR(40) NOT NULL COMMENT '会员订单号，M 开头，用于微信 out_trade_no',
    user_id        BIGINT      NOT NULL COMMENT '用户 id',
    plan_id        BIGINT      NOT NULL COMMENT '套餐 id',
    plan_name      VARCHAR(32) NOT NULL COMMENT '套餐名称快照',
    duration_days  INT         NOT NULL COMMENT '有效期天数快照，改套餐后老订单口径不变',
    amount         INT         NOT NULL COMMENT '支付金额（分）',
    status         VARCHAR(16) NOT NULL DEFAULT 'unpaid' COMMENT '状态：unpaid 待支付 / paid 已支付 / closed 已关闭',
    pay_channel    VARCHAR(16) DEFAULT NULL COMMENT '支付渠道：mp-weixin / h5',
    pay_time       DATETIME    DEFAULT NULL COMMENT '支付完成时间',
    transaction_id VARCHAR(64) DEFAULT NULL COMMENT '微信支付交易号',
    create_time    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by     VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by     VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted        TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user_id (user_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '会员卡购买订单';

-- 会员权益发放记录：券包按「年-月」、生日礼按「年」去重，保证定时任务重跑不多发
CREATE TABLE IF NOT EXISTS member_benefit_logs (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT      NOT NULL COMMENT '用户 id',
    type        VARCHAR(24) NOT NULL COMMENT '类型：monthly_coupon 每月券包 / birthday_coupon 生日礼',
    period      VARCHAR(10) NOT NULL COMMENT '周期：券包 2026-12，生日礼 2026',
    coupon_id   BIGINT      DEFAULT NULL COMMENT '发放的优惠券 id',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_type_period (user_id, type, period),
    KEY idx_type (type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '会员权益发放记录';

-- 秒杀活动：一条活动绑定一个商品/规格，库存独立于 goods_skus，避免和普通库存互相吃
CREATE TABLE IF NOT EXISTS seckill_activities (
    id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    goods_id       BIGINT      NOT NULL COMMENT '商品 id',
    sku_id         BIGINT      DEFAULT NULL COMMENT '规格 id，为空表示不限规格',
    seckill_price  INT         NOT NULL COMMENT '秒杀价（分）',
    stock          INT         NOT NULL DEFAULT 0 COMMENT '活动剩余库存',
    sold           INT         NOT NULL DEFAULT 0 COMMENT '已抢数量',
    per_user_limit INT         NOT NULL DEFAULT 1 COMMENT '每人限购数量',
    start_time     DATETIME    NOT NULL COMMENT '活动开始时间',
    end_time       DATETIME    NOT NULL COMMENT '活动结束时间',
    sort           INT         NOT NULL DEFAULT 0 COMMENT '排序号，越小越靠前',
    status         TINYINT     NOT NULL DEFAULT 1 COMMENT '状态：1 启用 0 停用',
    create_time    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by     VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by     VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted        TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_goods_id (goods_id),
    KEY idx_time (start_time, end_time),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '秒杀活动';

-- 订单营销快照：秒杀活动与积分抵扣都记在这里，订单主表不扩列
CREATE TABLE IF NOT EXISTS order_promotions (
    id              BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    order_id        BIGINT   NOT NULL COMMENT '订单 id',
    seckill_id      BIGINT   DEFAULT NULL COMMENT '秒杀活动 id',
    points_used     INT      NOT NULL DEFAULT 0 COMMENT '使用积分数',
    points_discount INT      NOT NULL DEFAULT 0 COMMENT '积分抵扣金额（分）',
    create_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by      VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by      VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted         TINYINT  NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_id (order_id),
    KEY idx_seckill_id (seckill_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单秒杀与积分快照';

-- 积分账户：一个用户一条，余额只通过原子 SQL 增减
CREATE TABLE IF NOT EXISTS points_accounts (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id     BIGINT   NOT NULL COMMENT '用户 id',
    points      INT      NOT NULL DEFAULT 0 COMMENT '可用积分',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT  NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户积分账户';

-- 积分流水：只追加，change_points 正数入账、负数出账
CREATE TABLE IF NOT EXISTS points_logs (
    id            BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id       BIGINT      NOT NULL COMMENT '用户 id',
    order_id      BIGINT      DEFAULT NULL COMMENT '关联订单 id',
    change_points INT         NOT NULL COMMENT '积分变动，正数入账、负数出账',
    type          VARCHAR(16) NOT NULL COMMENT '类型：earn 支付赠送 / spend 下单抵扣 / refund 关单退回',
    remark        VARCHAR(255) DEFAULT NULL COMMENT '说明',
    create_time   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by    VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by    VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted       TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_order_id (order_id),
    KEY idx_type (type)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '积分流水';

CREATE TABLE IF NOT EXISTS sys_admins (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(64)  NOT NULL COMMENT '登录账号',
    password    VARCHAR(255) NOT NULL COMMENT '口令摘要：pbkdf2 迭代次数$盐$摘要，base64',
    real_name   VARCHAR(64)  DEFAULT NULL COMMENT '显示名',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 正常 0 停用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32)  DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32)  DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '管理后台账号（系统模块）';

CREATE TABLE IF NOT EXISTS sys_menus (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    parent_id   BIGINT       NOT NULL DEFAULT 0 COMMENT '父菜单 id，0 表示顶级',
    title       VARCHAR(64)  NOT NULL COMMENT '菜单名称',
    path        VARCHAR(128) NOT NULL COMMENT '路由地址，如 /goods',
    component   VARCHAR(255) DEFAULT NULL COMMENT '组件路径（相对 src/views 的 vue 路径），无则用 path 兜底',
    icon        VARCHAR(64)  DEFAULT NULL COMMENT '侧栏图标名（Element Plus 图标组件名）',
    perm        VARCHAR(64)  DEFAULT NULL COMMENT '权限码，如 system:account；为空表示无需权限',
    visible     TINYINT      NOT NULL DEFAULT 1 COMMENT '是否显示在侧栏：1 显示 0 隐藏（隐藏页仍注册路由）',
    sort        INT          NOT NULL DEFAULT 0 COMMENT '排序，越小越靠前',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 启用 0 停用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32)  DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32)  DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    KEY idx_parent_id (parent_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '管理后台菜单（驱动前端动态路由与侧栏，权限码存 perm）';


CREATE TABLE IF NOT EXISTS sys_roles (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    role_code   VARCHAR(64)  NOT NULL COMMENT '角色编码，唯一',
    role_name   VARCHAR(64)  NOT NULL COMMENT '角色名称',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1 启用 0 停用',
    remark      VARCHAR(255) DEFAULT NULL COMMENT '备注',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32)  DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32)  DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_code (role_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '管理后台角色（权限由角色→菜单授权推导）';

CREATE TABLE IF NOT EXISTS sys_role_menus (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    role_id     BIGINT   NOT NULL COMMENT '角色 id',
    menu_id     BIGINT   NOT NULL COMMENT '菜单 id',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT  NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_role_menu (role_id, menu_id),
    KEY idx_menu_id (menu_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色与菜单的授权关系';


CREATE TABLE IF NOT EXISTS sys_admin_roles (
    id          BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    admin_id    BIGINT   NOT NULL COMMENT '管理员 id',
    role_id     BIGINT   NOT NULL COMMENT '角色 id',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    created_by  VARCHAR(32) DEFAULT NULL COMMENT '创建人',
    updated_by  VARCHAR(32) DEFAULT NULL COMMENT '修改人',
    deleted     TINYINT  NOT NULL DEFAULT 0 COMMENT '逻辑删除：0 未删除 1 已删除',
    PRIMARY KEY (id),
    UNIQUE KEY uk_admin_role (admin_id, role_id),
    KEY idx_role_id (role_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '管理员与角色的关系（多角色）';


-- 系统：操作审计（只追加，clean 走物理删除，所以不带 update_time / deleted）
CREATE TABLE IF NOT EXISTS sys_operate_audits (
    id              BIGINT    NOT NULL AUTO_INCREMENT COMMENT '主键',
    platform        VARCHAR(16)   NOT NULL DEFAULT 'admin' COMMENT '端：admin 管理后台 / mall 小程序与H5',
    module          VARCHAR(64)   DEFAULT NULL COMMENT '模块（按 /api/admin 首段映射菜单名）',
    action          VARCHAR(32)   DEFAULT NULL COMMENT '操作类型，取 HTTP 方法',
    trace_id        VARCHAR(64)   DEFAULT NULL COMMENT 'TraceId',
    event_id        VARCHAR(64)   DEFAULT NULL COMMENT '本次审计事件 id',
    result          VARCHAR(16)   DEFAULT NULL COMMENT '结果：成功/失败',
    message         VARCHAR(2000) DEFAULT NULL COMMENT '结果说明/失败原因',
    operator_no     VARCHAR(32)   DEFAULT NULL COMMENT '操作人登录名',
    operator_name   VARCHAR(64)   DEFAULT NULL COMMENT '操作人姓名',
    ip              VARCHAR(64)   DEFAULT NULL COMMENT '客户端 IP',
    method          VARCHAR(8)    DEFAULT NULL COMMENT '请求方法 GET/POST/PUT/DELETE',
    uri             TEXT          DEFAULT NULL COMMENT '请求地址（含查询串）',
    page            VARCHAR(255)  DEFAULT NULL COMMENT '来源页面（前端 X-Current-Page 请求头）',
    business_id     BIGINT        DEFAULT NULL COMMENT '业务 id（URI 中的数字段）',
    cost_ms         BIGINT        DEFAULT NULL COMMENT '耗时（毫秒）',
    slow            TINYINT       DEFAULT 0 COMMENT '是否慢操作（>=2000ms）：1 是 0 否',
    request_params  MEDIUMTEXT    DEFAULT NULL COMMENT '请求参数 JSON',
    response        MEDIUMTEXT    DEFAULT NULL COMMENT '响应内容 JSON',
    exception_type  VARCHAR(255)  DEFAULT NULL COMMENT '异常类型',
    exception_msg   MEDIUMTEXT    DEFAULT NULL COMMENT '异常消息',
    exception_stack MEDIUMTEXT    DEFAULT NULL COMMENT '异常堆栈',
    create_time     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (id),
    KEY idx_audit_time (create_time),
    KEY idx_audit_result (result),
    KEY idx_audit_operator (operator_no),
    KEY idx_audit_platform (platform)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '操作审计日志（只追加，不做逻辑删除）';

-- 系统：登录日志（只追加，不做逻辑删除）
CREATE TABLE IF NOT EXISTS sys_login_logs (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    platform    VARCHAR(16)  NOT NULL DEFAULT 'admin' COMMENT '端：admin 管理后台 / mall 小程序与H5',
    username    VARCHAR(64)  DEFAULT NULL COMMENT '登录名',
    real_name   VARCHAR(64)  DEFAULT NULL COMMENT '姓名',
    ip          VARCHAR(64)  DEFAULT NULL COMMENT '客户端 IP',
    location    VARCHAR(128) DEFAULT NULL COMMENT '登录地点（未接 IP 库，暂为空）',
    user_agent  VARCHAR(255) DEFAULT NULL COMMENT '浏览器/客户端 UA',
    result      VARCHAR(16)  DEFAULT NULL COMMENT '结果：成功/失败',
    message     VARCHAR(255) DEFAULT NULL COMMENT '结果说明/失败原因',
    login_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_ll_time (login_time),
    KEY idx_ll_result (result),
    KEY idx_ll_username (username),
    KEY idx_ll_platform (platform)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '登录日志（只追加，不做逻辑删除）';
