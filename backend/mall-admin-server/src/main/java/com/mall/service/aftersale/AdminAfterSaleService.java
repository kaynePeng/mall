package com.mall.service.aftersale;

import com.mall.common.PageResult;
import com.mall.dto.order.AdminAfterSaleVO;

public interface AdminAfterSaleService {

    PageResult<AdminAfterSaleVO> page(int page, int size, String status, String keyword);

    AdminAfterSaleVO detail(Long id);

    void approve(Long id, String remark);

    void reject(Long id, String remark);

    void receive(Long id, String remark);

    void refund(Long id, String remark);

    /** 换货发出：收到原商品后按同规格补发，扣同 SKU 库存并记新物流 */
    void exchangeShip(Long id, String company, String trackingNo, String remark);
}
