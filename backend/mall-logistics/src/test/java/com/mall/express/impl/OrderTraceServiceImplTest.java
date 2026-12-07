package com.mall.express.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.mall.common.BusinessException;
import com.mall.dto.order.OrderShipment;
import com.mall.dto.order.OrderTraceListVO;
import com.mall.entity.order.OrderTrace;
import com.mall.express.ExpressProvider;
import com.mall.express.ExpressProperties;
import com.mall.express.ExpressQuota;
import com.mall.express.ExpressQueryResult;
import com.mall.express.ExpressTraceNode;
import com.mall.mapper.order.OrderTraceMapper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 轨迹按需回源的纯单测：缓存、签收冻结、未配置降级三条分支最容易被改坏。
 * 归属校验不在这里——它属于订单域，本模块只接收 OrderShipment。
 */
@ExtendWith(MockitoExtension.class)
class OrderTraceServiceImplTest {

    @Mock private OrderTraceMapper orderTraceMapper;
    @Mock private ExpressProvider expressProvider;
    @Mock private ExpressQuota expressQuota;

    private ExpressProperties properties;
    private OrderTraceServiceImpl service;

    @BeforeEach
    void setUp() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, OrderTrace.class);

        properties = new ExpressProperties();
        properties.setEnabled(true);
        properties.setEBusinessId("test-id");
        properties.setAppKey("test-key");
        properties.setCacheMinutes(30);
        service = new OrderTraceServiceImpl(orderTraceMapper, expressProvider, expressQuota, properties);
    }

    /** 订单已签收就不再调快递接口，直接返回终态 */
    @Test
    void signedOrderNeverCallsProvider() {
        when(orderTraceMapper.selectList(any())).thenReturn(List.of(traceAt("signed", LocalDateTime.now().minusDays(2))));

        OrderTraceListVO vo = service.list(shipped());

        assertThat(vo.getList()).hasSize(1);
        assertThat(vo.getSupported()).isTrue();
        verify(expressProvider, never()).query(any(), any());
        verify(expressQuota, never()).tryAcquire();
    }

    /** 缓存未过期时不查快递，省配额 */
    @Test
    void freshCacheSkipsProvider() {
        OrderTrace cached = traceAt("transit", LocalDateTime.now().minusHours(1));
        cached.setCreateTime(LocalDateTime.now().minusMinutes(5));
        when(orderTraceMapper.selectList(any())).thenReturn(List.of(cached));

        service.list(shipped());

        verify(expressProvider, never()).query(any(), any());
    }

    /** 没配快递凭证时降级给提示，不发请求也不报错 */
    @Test
    void unconfiguredProviderDegradesWithoutQuery() {
        when(orderTraceMapper.selectList(any())).thenReturn(List.of());
        when(expressProvider.configured()).thenReturn(false);

        OrderTraceListVO vo = service.list(shipped());

        assertThat(vo.getSupported()).isFalse();
        assertThat(vo.getMessage()).contains("尚未配置");
        verify(expressProvider, never()).query(any(), any());
    }

    /** 查到的轨迹落库并原样返回 */
    @Test
    void queryResultIsPersistedAndReturned() {
        when(orderTraceMapper.selectList(any()))
                .thenReturn(List.of())
                .thenReturn(List.of(traceAt("delivering", LocalDateTime.now())));
        when(expressProvider.configured()).thenReturn(true);
        when(expressQuota.tryAcquire()).thenReturn(true);
        when(expressProvider.query("ZTO", "780123456789")).thenReturn(ExpressQueryResult.ok(List.of(
                new ExpressTraceNode("delivering", "【永州市】快件已到达冷水滩营业点", LocalDateTime.now()),
                new ExpressTraceNode("transit", "【长沙市】快件已发出", LocalDateTime.now().minusHours(6)))));

        OrderTraceListVO vo = service.list(shipped());

        ArgumentCaptor<OrderTrace> captor = ArgumentCaptor.forClass(OrderTrace.class);
        verify(orderTraceMapper, times(2)).insert(captor.capture());
        assertThat(captor.getAllValues()).allSatisfy(t -> {
            assertThat(t.getOrderId()).isEqualTo(1L);
            assertThat(t.getTrackingNo()).isEqualTo("780123456789");
            assertThat(t.getOrderNo()).isEqualTo("M202612060000001");
        });
        assertThat(vo.getList()).hasSize(1);
        assertThat(vo.getList().get(0).getStateText()).isEqualTo("派送中");
    }

    /** 快递方返回失败时把它的原始提示透给用户 */
    @Test
    void providerRejectionSurfacesItsOwnMessage() {
        when(orderTraceMapper.selectList(any())).thenReturn(List.of());
        when(expressProvider.configured()).thenReturn(true);
        when(expressQuota.tryAcquire()).thenReturn(true);
        when(expressProvider.query("SF", "SF2026120600001"))
                .thenReturn(ExpressQueryResult.rejected("该物流公司暂不支持轨迹查询，可复制单号自行查询"));

        OrderTraceListVO vo = service.list(new OrderShipment(1L, "M202612060000001", "顺丰速运", "SF2026120600001"));

        assertThat(vo.getSupported()).isTrue();
        assertThat(vo.getList()).isEmpty();
        assertThat(vo.getMessage()).contains("暂不支持轨迹查询");
        verify(orderTraceMapper, never()).insert(any(OrderTrace.class));
    }

    /** 空结果也进缓存，避免反复空查打爆接口 */
    @Test
    void emptyResultStillCachedInProcess() {
        when(orderTraceMapper.selectList(any())).thenReturn(List.of());
        when(expressProvider.configured()).thenReturn(true);
        when(expressQuota.tryAcquire()).thenReturn(true);
        when(expressProvider.query(any(), any())).thenReturn(ExpressQueryResult.empty());

        service.list(shipped());
        OrderTraceListVO second = service.list(shipped());

        // 没查到节点不会落库，但同一次访问窗口内不能再打第三方，否则每次开详情都烧一次额度
        verify(expressProvider, times(1)).query(any(), any());
        verify(expressQuota, times(1)).tryAcquire();
        assertThat(second.getMessage()).contains("更新中");
    }

    /** 未发货订单只给提示，不去查快递 */
    @Test
    void notShippedReturnsHintWithoutQuery() {
        OrderShipment pending = new OrderShipment(1L, "M202612060000001", null, null);

        OrderTraceListVO vo = service.list(pending);

        assertThat(vo.getMessage()).isEqualTo("订单尚未发货");
        verify(expressProvider, never()).query(any(), any());
        verify(orderTraceMapper, never()).insert(any(OrderTrace.class));
    }

    /** 后台手动刷新在未配置时明确报错，不能静默成功 */
    @Test
    void adminRefreshFailsLoudlyWhenUnconfigured() {
        when(expressProvider.configured()).thenReturn(false);

        assertThatThrownBy(() -> service.refresh(shipped()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("尚未配置");
    }

    private OrderShipment shipped() {
        return new OrderShipment(1L, "M202612060000001", "中通快递", "780123456789");
    }

    private OrderTrace traceAt(String state, LocalDateTime time) {
        OrderTrace trace = new OrderTrace();
        trace.setId(10L);
        trace.setOrderId(1L);
        trace.setState(state);
        trace.setContext("测试节点");
        trace.setTraceTime(time);
        trace.setCreateTime(time);
        return trace;
    }
}