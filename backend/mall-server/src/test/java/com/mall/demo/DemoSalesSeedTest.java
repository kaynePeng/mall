package com.mall.demo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.enums.AfterSaleStatus;
import com.mall.common.enums.OrderStatus;
import com.mall.dto.order.AfterSaleApplyReq;
import com.mall.dto.order.AfterSaleVO;
import com.mall.dto.order.OrderCreateReq;
import com.mall.dto.order.OrderItemReq;
import com.mall.dto.order.OrderVO;
import com.mall.entity.goods.Goods;
import com.mall.entity.goods.GoodsSku;
import com.mall.entity.order.Order;
import com.mall.entity.order.OrderItem;
import com.mall.entity.user.Address;
import com.mall.entity.user.User;
import com.mall.mapper.goods.GoodsMapper;
import com.mall.mapper.goods.GoodsSkuMapper;
import com.mall.mapper.order.OrderItemMapper;
import com.mall.mapper.order.OrderMapper;
import com.mall.mapper.user.AddressMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.service.aftersale.AfterSaleService;
import com.mall.service.order.OrderService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 经营看板演示数据：走真实链路铺最近 7 天的订单。
 *
 * <p>下单/支付/关单/确认收货/售后全部调用 service（库存扣减、销量累加、积分成长值、状态机都真的跑一遍），
 * 只有两处做不到走业务代码，用 SQL 兜住并在此说明：
 * <ul>
 *   <li>发货：发货在 mall-admin-server 的 AdminOrderService，mall-server 测试够不到，直接落 shipped + 物流信息；</li>
 *   <li>售后审核退款：同样在管理端，直接落 refunded + refund_time。</li>
 * </ul>
 *
 * <p>时间回拨：订单的 create_time/pay_time/ship_time/completed_at 需要落在过去 7 天，
 * 业务代码只会写当前时间，所以落库后再把时间戳改到历史上（纯展示用，不改状态）。
 *
 * <p>默认不执行，避免误写开发库；需要时：
 * <pre>
 *   $env:DEMO_SEED='true'; mvn -pl mall-server test -Dtest=DemoSalesSeedTest
 * </pre>
 * 重复执行先清理上一批 demo 用户的数据，并把库存与销量回滚，可反复跑。
 */
@SpringBootTest
@ActiveProfiles("dev")
@EnabledIfEnvironmentVariable(named = "DEMO_SEED", matches = "true")
class DemoSalesSeedTest {

    /** 只有这些状态的订单计入经营看板（与 AdminDashboardServiceImpl 保持一致） */
    private static final List<String> PAID_STATUSES = List.of(
            OrderStatus.PAID.getCode(), OrderStatus.SHIPPED.getCode(), OrderStatus.COMPLETED.getCode());

    /** 演示用户标记：清理和断言都靠它，不碰库里原有的真实测试数据 */
    private static final String DEMO_OPENID_LIKE = "demo\\_openid\\_%";

    /** 每天的单量：{距今天数, completed, shipped, paid, closed} */
    private static final int[][] PLAN = {
            {6, 6, 0, 0, 0},
            {5, 8, 0, 0, 0},
            {4, 12, 6, 0, 1},
            {3, 3, 11, 0, 0},
            {2, 5, 15, 0, 1},
            {1, 0, 20, 6, 1},
            {0, 0, 6, 14, 1},
    };

    private static final String[][] PEOPLE = {
            {"周子豪", "湖南省永州市冷水滩区湘江东路 66 号 3 栋 1202"},
            {"李慧", "湖南省永州市零陵区南津中路 21 号"},
            {"陈立", "广东省广州市天河区体育西路 108 号 8 楼"},
            {"黄嘉怡", "广东省深圳市南山区科技南十二路 18 号"},
            {"吴晓东", "湖南省长沙市岳麓区麓山南路 932 号"},
            {"刘敏", "江苏省南京市鼓楼区中山北路 200 号"},
            {"徐凯", "浙江省杭州市余杭区文一西路 969 号"},
            {"杨雪", "四川省成都市武侯区天府大道中段 500 号"},
            {"何宇航", "湖北省武汉市洪山区珞喻路 129 号"},
            {"罗静", "湖南省永州市祁阳市浯溪街道 12 号"},
            {"高文博", "北京市朝阳区望京东路 6 号院 2 号楼"},
            {"孙琳", "上海市徐汇区漕溪北路 88 号"},
            {"马思远", "山东省青岛市市南区香港中路 61 号"},
            {"朱倩", "福建省厦门市思明区湖滨南路 90 号"},
            {"胡文杰", "湖南省株洲市天元区珠江南路 199 号"},
            {"郭雨桐", "陕西省西安市雁塔区高新四路 8 号"},
            {"林浩", "广东省佛山市南海区桂城街道 33 号"},
            {"唐婉", "湖南省永州市双牌县泷泊镇 5 号"},
    };

    private static final String[] NICKNAMES = {
            "山野小铺", "爱吃橘子的猫", "阿凯", "Momo", "小满", "巷口的风", "拾光", "南山南",
            "周末不加班", "橘子汽水", "老陈的店", "晚风", "一只鹿", "石头", "小鹿乱撞", "城南旧事", "清风", "糖糖"};

    private static final String[] COMPANIES = {"顺丰速运", "中通快递", "圆通速递", "京东物流"};

    @Autowired private OrderService orderService;
    @Autowired private AfterSaleService afterSaleService;
    @Autowired private UserMapper userMapper;
    @Autowired private AddressMapper addressMapper;
    @Autowired private GoodsMapper goodsMapper;
    @Autowired private GoodsSkuMapper goodsSkuMapper;
    @Autowired private OrderMapper orderMapper;
    @Autowired private OrderItemMapper orderItemMapper;
    @Autowired private JdbcTemplate jdbc;

    private final Random random = new Random(20261207L);

    /** 可售 [商品, 规格]，按价格升序；下单时按天分层挑，让营业额随单量一起涨 */
    private List<GoodsSku> saleable = new ArrayList<>();
    private Map<Long, Goods> goodsById = new HashMap<>();
    /** 本地记剩余库存，避免挑到库存不够的规格让下单直接失败 */
    private Map<Long, Integer> stockLeft = new HashMap<>();

    /** 走真实下单、支付、发货、售后流程造演示数据，并校验金额、库存、销量都对得上（DEMO_SEED 开关控制） */
    @Test
    void seedDemoOrdersThroughBusinessFlow() {
        cleanPreviousBatch();

        snapshotBefore();
        List<User> users = createDemoUsers();
        List<Address> addresses = new ArrayList<>();
        for (int i = 0; i < users.size(); i++) {
            addresses.add(createAddress(users.get(i), i));
        }
        loadSaleableSkus();

        LocalDate today = LocalDate.now();
        List<Order> seeded = new ArrayList<>();
        int seq = 0;

        for (int[] row : PLAN) {
            int offset = row[0];
            LocalDate day = today.minusDays(offset);
            List<String> statuses = expandStatuses(row);
            Collections.shuffle(statuses, random);

            int i = 0;
            for (String status : statuses) {
                User user = users.get(seq % users.size());
                Address address = addresses.get(seq % addresses.size());
                seq++;

                LocalDateTime createdAt = createdAt(day, offset, i++);
                Long orderId = placeOrder(user, address, pickLines(offset), seq % 7 == 0 ? "尽快发货" : null);
                Order order = orderMapper.selectById(orderId);

                LocalDateTime paidAt = null;
                LocalDateTime shippedAt = null;
                LocalDateTime completedAt = null;
                LocalDateTime closedAt = null;

                if (OrderStatus.CLOSED.getCode().equals(status)) {
                    orderService.cancel(user.getId(), orderId);
                    closedAt = createdAt.plusMinutes(31);
                } else {
                    paidAt = createdAt.plusMinutes(1 + seq % 3);
                    orderService.markPaid(orderId, "TESTWX" + order.getOrderNo());

                    if (!OrderStatus.PAID.getCode().equals(status)) {
                        shippedAt = clampBeforeNow(paidAt.plusHours(6 + seq % 18));
                        if (!shippedAt.isAfter(paidAt)) {
                            shippedAt = paidAt.plusHours(3);
                        }
                        ship(orderId, seq, shippedAt);
                        if (OrderStatus.COMPLETED.getCode().equals(status)) {
                            orderService.confirmReceipt(user.getId(), orderId);
                            completedAt = clampBeforeNow(paidAt.plusHours(48 + seq % 24));
                        }
                    }
                }

                backdate(orderId, createdAt, paidAt, shippedAt, completedAt, closedAt);
                seeded.add(orderMapper.selectById(orderId));
            }
        }

        seedAfterSales(seeded);
        markDemoRows();

        assertSeededShape(seeded);
        assertAmountConsistent(seeded);
        assertStockAndSalesRolledByBusinessCode(seeded);
        assertAfterSales();
        printDashboardShape();
    }

    // ---------------------------------------------------------------- 清理

    /**
     * 清理上一批演示数据：先按明细回滚库存与销量，再删张单。
     * 首跑时没有数据，不产生任何影响。
     */
    private void cleanPreviousBatch() {
        jdbc.update("""
                UPDATE goods_skus s
                  JOIN (SELECT i.sku_id sku, SUM(i.quantity) q
                          FROM order_items i
                          JOIN orders o ON o.id = i.order_id
                          JOIN users u ON u.id = o.user_id
                         WHERE u.openid_mp LIKE ? AND o.status <> 'closed'
                         GROUP BY i.sku_id) t ON t.sku = s.id
                   SET s.stock = s.stock + t.q
                """, DEMO_OPENID_LIKE);
        jdbc.update("""
                UPDATE goods g
                  JOIN (SELECT i.goods_id gid, SUM(i.quantity) q
                          FROM order_items i
                          JOIN orders o ON o.id = i.order_id
                          JOIN users u ON u.id = o.user_id
                         WHERE u.openid_mp LIKE ? AND o.status <> 'closed'
                         GROUP BY i.goods_id) t ON t.gid = g.id
                   SET g.sales = GREATEST(g.sales - t.q, 0)
                """, DEMO_OPENID_LIKE);
        jdbc.update("DELETE a FROM after_sales a JOIN orders o ON o.id = a.order_id JOIN users u ON u.id = o.user_id WHERE u.openid_mp LIKE ?", DEMO_OPENID_LIKE);
        jdbc.update("DELETE i FROM order_items i JOIN orders o ON o.id = i.order_id JOIN users u ON u.id = o.user_id WHERE u.openid_mp LIKE ?", DEMO_OPENID_LIKE);
        jdbc.update("DELETE o FROM orders o JOIN users u ON u.id = o.user_id WHERE u.openid_mp LIKE ?", DEMO_OPENID_LIKE);
        jdbc.update("DELETE FROM users WHERE openid_mp LIKE ?", DEMO_OPENID_LIKE);
    }

    // ---------------------------------------------------------------- 造数据

    private List<User> createDemoUsers() {
        List<User> users = new ArrayList<>();
        for (int i = 0; i < PEOPLE.length; i++) {
            User user = new User();
            user.setOpenidMp(String.format("demo_openid_%02d", i + 1));
            user.setNickname(NICKNAMES[i]);
            user.setPhone("138" + (10000000 + (i + 6) * 137));
            user.setStatus(1);
            userMapper.insert(user);
            users.add(user);
        }
        return users;
    }

    private Address createAddress(User user, int idx) {
        Address address = new Address();
        address.setUserId(user.getId());
        address.setName(PEOPLE[idx][0]);
        address.setPhone(user.getPhone());
        // province/city/district 留空，详细地址直接放完整地址，收货地址快照才不会重复拼接省市
        address.setProvince("");
        address.setCity("");
        address.setDistrict("");
        address.setDetail(PEOPLE[idx][1]);
        address.setIsDefault(1);
        addressMapper.insert(address);
        return address;
    }

    /** 商品与规格：只取上架且有库存的，按价格升序供分层挑选 */
    private void loadSaleableSkus() {
        List<Goods> goodsList = goodsMapper.selectList(new LambdaQueryWrapper<Goods>().eq(Goods::getStatus, 1));
        goodsList.forEach(g -> goodsById.put(g.getId(), g));
        saleable = goodsSkuMapper.selectList(new LambdaQueryWrapper<GoodsSku>()
                .eq(GoodsSku::getStatus, 1)
                .orderByAsc(GoodsSku::getPrice)).stream()
                .filter(s -> goodsById.containsKey(s.getGoodsId()))
                .filter(s -> s.getStock() != null && s.getStock() > 0)
                .collect(Collectors.toList());
        saleable.forEach(s -> stockLeft.put(s.getId(), s.getStock()));
        assertThat(saleable).as("在售规格不能为空").isNotEmpty();
    }

    private List<OrderItemReq> pickLines(int offset) {
        int lines = random.nextInt(100) < (offset <= 2 ? 65 : 30) ? 2 : 1;
        List<OrderItemReq> picked = new ArrayList<>();
        List<Long> used = new ArrayList<>();
        for (int i = 0; i < lines; i++) {
            GoodsSku sku = pickSku(offset, used);
            if (sku == null) {
                break;
            }
            int qty = random.nextInt(100) < (sku.getPrice() < 30000 ? 30 : 10) ? 2 : 1;
            if (stockLeft.get(sku.getId()) < qty) {
                qty = 1;
            }
            stockLeft.put(sku.getId(), stockLeft.get(sku.getId()) - qty);
            used.add(sku.getId());

            OrderItemReq line = new OrderItemReq();
            line.setGoodsId(sku.getGoodsId());
            line.setSkuId(sku.getId());
            line.setQuantity(qty);
            picked.add(line);
        }
        return picked;
    }

    /**
     * 分层挑货：越靠近今天越容易出中高单价商品，营业额才会跟着单量一起往上走。
     * 价格区间按在售规格的价格分三档。
     */
    private GoodsSku pickSku(int offset, List<Long> exclude) {
        int n = saleable.size();
        int lowEnd = Math.max(1, (int) (n * 0.55));
        int midEnd = Math.max(lowEnd + 1, (int) (n * 0.85));
        int r = random.nextInt(100);
        int[] range;
        if (offset >= 5) {
            range = r < 85 ? new int[]{0, lowEnd} : new int[]{lowEnd, midEnd};
        } else if (offset == 4) {
            range = r < 60 ? new int[]{0, lowEnd} : (r < 92 ? new int[]{lowEnd, midEnd} : new int[]{midEnd, n});
        } else if (offset == 3) {
            range = r < 35 ? new int[]{0, lowEnd} : (r < 80 ? new int[]{lowEnd, midEnd} : new int[]{midEnd, n});
        } else {
            range = r < 15 ? new int[]{0, lowEnd} : (r < 55 ? new int[]{lowEnd, midEnd} : new int[]{midEnd, n});
        }
        List<GoodsSku> pool = new ArrayList<>();
        for (int i = Math.max(0, range[0]); i < Math.min(n, range[1]); i++) {
            GoodsSku s = saleable.get(i);
            if (stockLeft.get(s.getId()) > 0 && !exclude.contains(s.getId())) {
                pool.add(s);
            }
        }
        if (pool.isEmpty()) {
            saleable.stream()
                    .filter(s -> stockLeft.get(s.getId()) > 0 && !exclude.contains(s.getId()))
                    .findFirst().ifPresent(pool::add);
        }
        return pool.isEmpty() ? null : pool.get(random.nextInt(pool.size()));
    }

    private Long placeOrder(User user, Address address, List<OrderItemReq> lines, String remark) {
        OrderCreateReq req = new OrderCreateReq();
        req.setItems(lines);
        req.setAddressId(address.getId());
        req.setRemark(remark);
        OrderVO vo = orderService.create(user.getId(), req);
        return Long.valueOf(vo.getId());
    }

    /** 发货在 mall-admin-server，本模块测试只落状态与物流，不做 AdminOrderService 的校验 */
    private void ship(Long orderId, int seq, LocalDateTime shipTime) {
        jdbc.update("UPDATE orders SET status = ?, company = ?, tracking_no = ?, ship_time = ? WHERE id = ?",
                OrderStatus.SHIPPED.getCode(), COMPANIES[seq % COMPANIES.length],
                "SF" + String.format("%012d", 700000000L + orderId * 37), shipTime, orderId);
    }

    private void backdate(Long orderId, LocalDateTime createdAt, LocalDateTime paidAt,
                          LocalDateTime shippedAt, LocalDateTime completedAt, LocalDateTime closedAt) {
        jdbc.update("UPDATE orders SET create_time = ?, update_time = ?, pay_time = ?, ship_time = ?, completed_at = ?, close_time = ? WHERE id = ?",
                createdAt, paidAt != null ? paidAt : createdAt, paidAt, shippedAt, completedAt, closedAt, orderId);
    }

    private List<String> expandStatuses(int[] row) {
        List<String> statuses = new ArrayList<>();
        for (int i = 0; i < row[1]; i++) {
            statuses.add(OrderStatus.COMPLETED.getCode());
        }
        for (int i = 0; i < row[2]; i++) {
            statuses.add(OrderStatus.SHIPPED.getCode());
        }
        for (int i = 0; i < row[3]; i++) {
            statuses.add(OrderStatus.PAID.getCode());
        }
        for (int i = 0; i < row[4]; i++) {
            statuses.add(OrderStatus.CLOSED.getCode());
        }
        return statuses;
    }

    private LocalDateTime createdAt(LocalDate day, int offset, int i) {
        int hour = offset == 0 ? 9 + i % 6 : 9 + (i * 5) % 12;
        LocalDateTime createdAt = day.atTime(hour, (i * 13) % 60, (i * 7) % 60);
        LocalDateTime latest = LocalDateTime.now().minusMinutes(10);
        return createdAt.isAfter(latest) ? latest.minusMinutes(i + 1L) : createdAt;
    }

    private LocalDateTime clampBeforeNow(LocalDateTime time) {
        LocalDateTime latest = LocalDateTime.now().minusMinutes(15);
        return time.isAfter(latest) ? latest : time;
    }

    // ---------------------------------------------------------------- 售后

    private void seedAfterSales(List<Order> seeded) {
        // 1 单今天登记退款：给看板一个健康的退款率，而不是 0
        Order refunded = seeded.stream()
                .filter(o -> OrderStatus.COMPLETED.getCode().equals(o.getStatus()))
                .min((a, b) -> Integer.compare(a.getPayAmount(), b.getPayAmount()))
                .orElseThrow();
        AfterSaleVO vo = applyAfterSale(refunded, "refund_only", "quality", "收到货有轻微破损，申请退款");
        int amount = vo.getAmount() == null ? refunded.getPayAmount() : Integer.parseInt(vo.getAmount().toString());
        LocalDateTime refundTime = LocalDateTime.now().withHour(10).withMinute(24).withSecond(0).withNano(0);
        jdbc.update("""
                UPDATE after_sales SET status = ?, audit_remark = ?, audit_time = ?, refund_time = ?, create_time = ?, update_time = ?
                 WHERE id = ?
                """, AfterSaleStatus.REFUNDED.getCode(), "已核实，同意退款",
                refundTime.minusMinutes(11), refundTime, refundTime.minusMinutes(28), refundTime,
                Long.valueOf(vo.getId()));
        jdbc.update("UPDATE orders SET refunded_amount = ? WHERE id = ?", amount, refunded.getId());
        jdbc.update("UPDATE order_items SET refunded_amount = pay_amount WHERE order_id = ?", refunded.getId());

        // 2 单待审核：运营端有待办，看板“待处理售后”不是 0
        List<Order> shipped = seeded.stream()
                .filter(o -> OrderStatus.SHIPPED.getCode().equals(o.getStatus()))
                .collect(Collectors.toList());
        assertThat(shipped).as("待审核售后需要已发货订单").hasSizeGreaterThanOrEqualTo(2);

        AfterSaleVO pending1 = applyAfterSale(shipped.get(shipped.size() - 1), "return_refund", "size", "尺码不合适，想换一件小一码");
        AfterSaleVO pending2 = applyAfterSale(shipped.get(shipped.size() - 2), "refund_only", "no_need", "下错单了，麻烦帮忙退款");
        LocalDateTime created1 = shipped.get(shipped.size() - 1).getPayTime().plusHours(20);
        LocalDateTime created2 = LocalDateTime.now().minusHours(3);
        jdbc.update("UPDATE after_sales SET create_time = ?, update_time = ? WHERE id = ?", created1, created1, Long.valueOf(pending1.getId()));
        jdbc.update("UPDATE after_sales SET create_time = ?, update_time = ? WHERE id = ?", created2, created2, Long.valueOf(pending2.getId()));
    }

    private AfterSaleVO applyAfterSale(Order order, String type, String reason, String description) {
        AfterSaleApplyReq req = new AfterSaleApplyReq();
        req.setOrderId(order.getId());
        req.setType(type);
        req.setReason(reason);
        req.setDescription(description);
        return afterSaleService.apply(order.getUserId(), req);
    }

    /** 审计字段补上来源标记，方便一眼认出是演示数据、也方便按它清理 */
    private void markDemoRows() {
        jdbc.update("UPDATE orders o JOIN users u ON u.id = o.user_id SET o.created_by = 'demo-seed', o.updated_by = 'demo-seed' WHERE u.openid_mp LIKE ?", DEMO_OPENID_LIKE);
        jdbc.update("UPDATE order_items i JOIN orders o ON o.id = i.order_id JOIN users u ON u.id = o.user_id SET i.created_by = 'demo-seed', i.updated_by = 'demo-seed' WHERE u.openid_mp LIKE ?", DEMO_OPENID_LIKE);
        jdbc.update("UPDATE after_sales a JOIN orders o ON o.id = a.order_id JOIN users u ON u.id = o.user_id SET a.created_by = 'demo-seed', a.updated_by = 'demo-seed' WHERE u.openid_mp LIKE ?", DEMO_OPENID_LIKE);
        jdbc.update("UPDATE users SET created_by = 'demo-seed', updated_by = 'demo-seed' WHERE openid_mp LIKE ?", DEMO_OPENID_LIKE);
    }

    // ---------------------------------------------------------------- 断言

    private void assertSeededShape(List<Order> seeded) {
        assertThat(seeded).hasSize(116);
        for (int[] row : PLAN) {
            LocalDate day = LocalDate.now().minusDays(row[0]);
            long expected = row[1] + row[2] + row[3];
            long actual = seeded.stream()
                    .filter(o -> PAID_STATUSES.contains(o.getStatus()))
                    .filter(o -> o.getPayTime().toLocalDate().equals(day))
                    .count();
            assertThat(actual).as("%s 计入看板的订单数", day).isEqualTo(expected);
        }
        long closed = seeded.stream().filter(o -> OrderStatus.CLOSED.getCode().equals(o.getStatus())).count();
        assertThat(closed).as("已关闭订单").isEqualTo(4);
    }

    /** 行实付之和 + 运费 = 订单实付，且总额 = 单价 × 数量 - 优惠（本项目金额口径） */
    private void assertAmountConsistent(List<Order> seeded) {
        for (Order order : seeded) {
            List<OrderItem> items = orderItemMapper.selectList(
                    new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()));
            int lineSum = items.stream().mapToInt(i -> i.getPayAmount() == null ? 0 : i.getPayAmount()).sum();
            int freight = order.getFreightAmount() == null ? 0 : order.getFreightAmount();
            assertThat(lineSum + freight)
                    .as("订单 %s 的明细实付 + 运费 应等于应付", order.getOrderNo())
                    .isEqualTo(order.getPayAmount());
            int goodsAmount = items.stream().mapToInt(i -> i.getPrice() * i.getQuantity()).sum();
            assertThat(goodsAmount - order.getDiscountAmount())
                    .as("订单 %s 的商品金额 - 优惠 应等于明细实付", order.getOrderNo())
                    .isEqualTo(lineSum);
        }
    }

    /** 库存与销量必须是业务代码改的：库存减少 = 已支付单的件数，销量增加 = 同样件数 */
    private void assertStockAndSalesRolledByBusinessCode(List<Order> seeded) {
        Map<Long, Integer> skuExpected = new HashMap<>();
        Map<Long, Integer> goodsExpected = new HashMap<>();
        for (Order order : seeded) {
            if (OrderStatus.CLOSED.getCode().equals(order.getStatus())) {
                continue; // 关单已回补库存
            }
            for (OrderItem item : orderItemMapper.selectList(
                    new LambdaQueryWrapper<OrderItem>().eq(OrderItem::getOrderId, order.getId()))) {
                if (item.getSkuId() != null) {
                    skuExpected.merge(item.getSkuId(), item.getQuantity(), Integer::sum);
                }
                goodsExpected.merge(item.getGoodsId(), item.getQuantity(), Integer::sum);
            }
        }
        skuExpected.forEach((skuId, qty) -> {
            GoodsSku sku = goodsSkuMapper.selectById(skuId);
            assertThat(sku.getStock())
                    .as("规格 %s 库存应被下单扣减 %s 件", skuId, qty)
                    .isEqualTo(stockBefore.get(skuId) - qty);
        });
        goodsExpected.forEach((goodsId, qty) -> {
            Goods goods = goodsMapper.selectById(goodsId);
            assertThat(goods.getSales())
                    .as("商品 %s 的销量应由支付回调累加 %s 件", goodsId, qty)
                    .isEqualTo(salesBefore.get(goodsId) + qty);
        });
    }

    private void assertAfterSales() {
        Integer pending = jdbc.queryForObject(
                "SELECT COUNT(*) FROM after_sales a JOIN users u ON u.id = a.user_id WHERE u.openid_mp LIKE ? AND a.status = 'pending'",
                Integer.class, DEMO_OPENID_LIKE);
        assertThat(pending).as("待处理售后").isEqualTo(2);

        Integer refundedToday = jdbc.queryForObject(
                "SELECT COUNT(*) FROM after_sales a JOIN users u ON u.id = a.user_id WHERE u.openid_mp LIKE ? AND a.status = 'refunded' AND a.refund_time >= ?",
                Integer.class, DEMO_OPENID_LIKE, LocalDate.now().atStartOfDay());
        assertThat(refundedToday).as("今日退款单数").isEqualTo(1);
    }

    /** 打印看板会显示的形状：7 天趋势 + 今日核心指标 */
    private void printDashboardShape() {
        StringBuilder sb = new StringBuilder("\n看板 7 天趋势：\n");
        for (int[] row : PLAN) {
            LocalDate day = LocalDate.now().minusDays(row[0]);
            Map<String, Object> r = jdbc.queryForMap("""
                    SELECT COUNT(*) c, IFNULL(SUM(o.pay_amount), 0) amt
                      FROM orders o JOIN users u ON u.id = o.user_id
                     WHERE u.openid_mp LIKE ? AND o.status IN ('paid','shipped','completed') AND DATE(o.pay_time) = ?
                    """, DEMO_OPENID_LIKE, day);
            sb.append(String.format("  %s  %3d 单  %10.2f 元%n", day, ((Number) r.get("c")).intValue(), ((Number) r.get("amt")).doubleValue() / 100));
        }
        Map<String, Object> today = jdbc.queryForMap("""
                SELECT COUNT(*) c, IFNULL(SUM(o.pay_amount), 0) amt FROM orders o JOIN users u ON u.id = o.user_id
                 WHERE u.openid_mp LIKE ? AND o.status IN ('paid','shipped','completed') AND o.pay_time >= ?
                """, DEMO_OPENID_LIKE, LocalDate.now().atStartOfDay());
        sb.append(String.format("今日：%d 单 / %.2f 元%n", ((Number) today.get("c")).intValue(), ((Number) today.get("amt")).doubleValue() / 100));
        System.out.println(sb);
    }

    // 快照，用于校验库存/销量确实被业务代码改过
    private final Map<Long, Integer> stockBefore = new HashMap<>();
    private final Map<Long, Integer> salesBefore = new HashMap<>();

    private void snapshotBefore() {
        stockBefore.clear();
        salesBefore.clear();
        goodsMapper.selectList(new LambdaQueryWrapper<Goods>().eq(Goods::getStatus, 1))
                .forEach(g -> salesBefore.put(g.getId(), g.getSales() == null ? 0 : g.getSales()));
        snapshotStocks();
    }

    private void snapshotStocks() {
        goodsSkuMapper.selectList(new LambdaQueryWrapper<GoodsSku>().eq(GoodsSku::getStatus, 1))
                .forEach(s -> stockBefore.put(s.getId(), s.getStock()));
    }
}
