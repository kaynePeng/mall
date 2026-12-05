package com.mall.service.goods;

import com.mall.common.PageResult;
import com.mall.dto.goods.AdminGoodsDetailVO;
import com.mall.dto.goods.AdminGoodsReq;
import com.mall.dto.goods.AdminGoodsVO;

/**
 * 管理端商品维护：分页、详情、保存（含图片与 SKU）、上下架、删除。
 */
public interface AdminGoodsService {

    PageResult<AdminGoodsVO> page(int page, int pageSize, String keyword, Long categoryId, Integer status);

    AdminGoodsDetailVO detail(Long id);

    Long save(AdminGoodsReq req);

    void updateStatus(Long id, Integer status);

    void delete(Long id);
}
