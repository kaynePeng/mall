package com.mall.service.order;

import com.mall.common.PageResult;
import com.mall.dto.order.AdminOrderRemarkReq;
import com.mall.dto.order.AdminOrderVO;
import com.mall.dto.order.AdminShipReq;
import com.mall.dto.order.OrderShipment;

import java.time.LocalDate;

public interface AdminOrderService {

    PageResult<AdminOrderVO> page(int page, int size, String status, String keyword,
                                  LocalDate startDate, LocalDate endDate);

    AdminOrderVO detail(Long id);

    /** 物流模块入参：只取发货需要的字段，物流域不直接查 orders 表 */
    OrderShipment shipment(Long id);

    void ship(Long id, AdminShipReq req);

    void close(Long id);

    void remark(Long id, AdminOrderRemarkReq req);

    /** 按当前筛选条件导出 .xlsx（上限 ExcelExporter.MAX_ROWS 条） */
    byte[] exportExcel(String status, String keyword, LocalDate startDate, LocalDate endDate);
}
