package com.mall.service.aftersale;

import com.mall.common.PageResult;
import com.mall.dto.order.AdminAfterSaleVO;

public interface AdminAfterSaleService {

    PageResult<AdminAfterSaleVO> page(int page, int size, String status, String keyword);

    AdminAfterSaleVO detail(Long id);

    void approve(Long id, String remark);

    void reject(Long id, String remark);

    void receive(Long id, String remark);

    /**
     * 退款：offline=false 走微信原路退回（未配置直接报错，不伪造成功），true 表示线下已退只登记结果。
     * actualAmount 为空按应退全额；改小时差额记为运营减免，必须填 remark 说明原因。
     */
    void refund(Long id, String remark, boolean offline, Integer actualAmount);

    /**
     * 查询微信退款结果（回调没到时的兜底）：SUCCESS 当场结算，ABNORMAL / CLOSED 退回可重试状态。
     * 返回刷新后的详情。
     */
    AdminAfterSaleVO refreshRefund(Long id);

    /** 换货发出：收到原商品后按同规格补发，扣同 SKU 库存并记新物流 */
    void exchangeShip(Long id, String company, String trackingNo, String remark);

    /** 按当前筛选条件导出 .xlsx（上限 ExcelExporter.MAX_ROWS 条） */
    byte[] exportExcel(String status, String keyword);
}
