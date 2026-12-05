package com.mall.service.aftersale;

import com.mall.common.PageResult;
import com.mall.dto.order.AfterSaleApplyReq;
import com.mall.dto.order.AfterSaleVO;

public interface AfterSaleService {

    AfterSaleVO apply(Long userId, AfterSaleApplyReq req);

    PageResult<AfterSaleVO> page(Long userId, int page, int pageSize);

    AfterSaleVO detail(Long userId, Long id);
}
