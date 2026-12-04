package com.mall.service.catalog;

import com.mall.dto.AdminBannerReq;
import com.mall.dto.AdminBannerVO;
import com.mall.dto.AdminCategoryReq;
import com.mall.dto.AdminCategoryVO;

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
