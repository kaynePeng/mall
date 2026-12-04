package com.mall.service.aftersale;

import com.mall.common.PageResult;
import com.mall.dto.AfterSaleApplyReq;
import com.mall.dto.AfterSaleVO;

public interface AfterSaleService {

    AfterSaleVO apply(Long userId, AfterSaleApplyReq req);

    PageResult<AfterSaleVO> page(Long userId, int page, int pageSize);

    AfterSaleVO detail(Long userId, Long id);
}
