package com.mall.service.catalog;

import com.mall.dto.goods.AdminBannerReq;
import com.mall.dto.goods.AdminBannerVO;
import com.mall.dto.goods.AdminCategoryReq;
import com.mall.dto.goods.AdminCategoryVO;

import java.util.List;

/**
 * 管理端商品目录：分类与轮播的维护及上下线。
 */
public interface AdminCatalogService {

    List<AdminCategoryVO> listCategories();

    Long saveCategory(AdminCategoryReq req);

    void updateCategoryStatus(Long id, Integer status);

    void deleteCategory(Long id);

    List<AdminBannerVO> listBanners();

    Long saveBanner(AdminBannerReq req);

    void updateBannerStatus(Long id, Integer status);

    void deleteBanner(Long id);
}
