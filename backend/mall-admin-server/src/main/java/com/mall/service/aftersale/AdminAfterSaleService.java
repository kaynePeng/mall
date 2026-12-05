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
}
