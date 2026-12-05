package com.mall.service.goods;

import com.mall.common.PageResult;
import com.mall.dto.goods.BannerVO;
import com.mall.dto.goods.CategoryVO;
import com.mall.dto.goods.GoodsDetailVO;
import com.mall.dto.goods.GoodsVO;
import com.mall.entity.goods.Goods;

import java.util.List;

/**
 * C 端商品域：轮播、分类、商品分页与详情。
 */
public interface GoodsService {

    List<BannerVO> listBanners();

    List<CategoryVO> listCategories();

    PageResult<GoodsVO> pageGoods(int page, int pageSize, Long categoryId, String keyword,
                                  String sort, Integer minPrice, Integer maxPrice, boolean onlyStock);

    GoodsDetailVO detail(Long id);

    /** 供收藏等聚合场景复用同一套商品字段映射 */
    GoodsVO toGoodsVO(Goods goods);
}
