package com.mall.service.order;

import com.mall.common.PageResult;
import com.mall.dto.order.AdminOrderRemarkReq;
import com.mall.dto.order.AdminOrderVO;
import com.mall.dto.order.AdminShipReq;

import java.time.LocalDate;

public interface AdminOrderService {

    PageResult<AdminOrderVO> page(int page, int size, String status, String keyword,
                                  LocalDate startDate, LocalDate endDate);

    AdminOrderVO detail(Long id);

    void ship(Long id, AdminShipReq req);

    void close(Long id);

    void remark(Long id, AdminOrderRemarkReq req);
}
