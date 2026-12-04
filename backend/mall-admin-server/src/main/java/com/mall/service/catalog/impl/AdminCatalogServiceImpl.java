package com.mall.service.catalog.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.dto.AdminBannerReq;
import com.mall.dto.AdminBannerVO;
import com.mall.dto.AdminCategoryReq;
import com.mall.dto.AdminCategoryVO;
import com.mall.entity.Banner;
import com.mall.entity.Category;
import com.mall.mapper.BannerMapper;
import com.mall.mapper.CategoryMapper;
import com.mall.service.catalog.AdminCatalogService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 后台分类与首页轮播维护。两者都是「排序 + 启停 + 图片」的小表，放一个 service 里够用。
 */
@Service
public class AdminCatalogServiceImpl implements AdminCatalogService {

    private final CategoryMapper categoryMapper;
    private final BannerMapper bannerMapper;

    public AdminCatalogServiceImpl(CategoryMapper categoryMapper, BannerMapper bannerMapper) {
        this.categoryMapper = categoryMapper;
        this.bannerMapper = bannerMapper;
    }

    public List<AdminCategoryVO> listCategories() {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                        .orderByAsc(Category::getSort).orderByAsc(Category::getId))
                .stream().map(c -> {
                    AdminCategoryVO vo = new AdminCategoryVO();
                    vo.setId(c.getId());
                    vo.setName(c.getName());
                    vo.setIcon(c.getIcon());
                    vo.setSort(c.getSort());
                    vo.setStatus(c.getStatus());
                    return vo;
                }).toList();
    }

    @Transactional
    public Long saveCategory(AdminCategoryReq req) {
        Category category = req.getId() == null ? new Category() : categoryMapper.selectById(req.getId());
        if (category == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "分类不存在");
        }
        category.setName(req.getName());
        category.setIcon(req.getIcon());
        category.setSort(req.getSort() == null ? 0 : req.getSort());
        category.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        if (category.getId() == null) {
            categoryMapper.insert(category);
        } else {
            categoryMapper.updateById(category);
        }
        return category.getId();
    }

    @Transactional
    public void updateCategoryStatus(Long id, Integer status) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "分类不存在");
        }
        category.setStatus(requireStatus(status));
        categoryMapper.updateById(category);
    }

    public List<AdminBannerVO> listBanners() {
        return bannerMapper.selectList(new LambdaQueryWrapper<Banner>()
                        .orderByAsc(Banner::getSort).orderByAsc(Banner::getId))
                .stream().map(b -> {
                    AdminBannerVO vo = new AdminBannerVO();
                    vo.setId(b.getId());
                    vo.setImage(b.getImage());
                    vo.setLink(b.getLink());
                    vo.setSort(b.getSort());
                    vo.setStatus(b.getStatus());
                    return vo;
                }).toList();
    }

    @Transactional
    public Long saveBanner(AdminBannerReq req) {
        Banner banner = req.getId() == null ? new Banner() : bannerMapper.selectById(req.getId());
        if (banner == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "轮播不存在");
        }
        banner.setImage(req.getImage());
        banner.setLink(req.getLink());
        banner.setSort(req.getSort() == null ? 0 : req.getSort());
        banner.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        if (banner.getId() == null) {
            bannerMapper.insert(banner);
        } else {
            bannerMapper.updateById(banner);
        }
        return banner.getId();
    }

    @Transactional
    public void updateBannerStatus(Long id, Integer status) {
        Banner banner = bannerMapper.selectById(id);
        if (banner == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "轮播不存在");
        }
        banner.setStatus(requireStatus(status));
        bannerMapper.updateById(banner);
    }

    private int requireStatus(Integer status) {
        if (status == null || status < 0 || status > 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "状态只能是 1 启用 或 0 停用");
        }
        return status;
    }
}



