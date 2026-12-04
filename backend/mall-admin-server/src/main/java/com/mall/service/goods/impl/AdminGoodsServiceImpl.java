package com.mall.service.goods.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.PageResult;
import com.mall.dto.AdminGoodsDetailVO;
import com.mall.dto.AdminGoodsReq;
import com.mall.dto.AdminGoodsVO;
import com.mall.dto.AdminSkuReq;
import com.mall.entity.Category;
import com.mall.entity.Goods;
import com.mall.entity.GoodsImage;
import com.mall.entity.GoodsSku;
import com.mall.mapper.CategoryMapper;
import com.mall.mapper.GoodsImageMapper;
import com.mall.mapper.GoodsMapper;
import com.mall.mapper.GoodsSkuMapper;
import com.mall.service.goods.AdminGoodsService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 后台商品维护：上下架、图片/视频、规格价格与库存。C 端只读，写入口全在这里。
 */
@Service
public class AdminGoodsServiceImpl implements AdminGoodsService {

    private final GoodsMapper goodsMapper;
    private final GoodsImageMapper goodsImageMapper;
    private final GoodsSkuMapper goodsSkuMapper;
    private final CategoryMapper categoryMapper;

    public AdminGoodsServiceImpl(GoodsMapper goodsMapper, GoodsImageMapper goodsImageMapper,
                             GoodsSkuMapper goodsSkuMapper, CategoryMapper categoryMapper) {
        this.goodsMapper = goodsMapper;
        this.goodsImageMapper = goodsImageMapper;
        this.goodsSkuMapper = goodsSkuMapper;
        this.categoryMapper = categoryMapper;
    }

    public PageResult<AdminGoodsVO> page(int page, int pageSize, String keyword, Long categoryId, Integer status) {
        Page<Goods> result = goodsMapper.selectPage(new Page<>(page, pageSize),
                new LambdaQueryWrapper<Goods>()
                        .like(keyword != null && !keyword.isBlank(), Goods::getName, keyword)
                        .eq(categoryId != null, Goods::getCategoryId, categoryId)
                        .eq(status != null, Goods::getStatus, status)
                        .orderByAsc(Goods::getSort)
                        .orderByDesc(Goods::getId));
        Map<Long, String> categoryNames = new HashMap<>();
        categoryMapper.selectList(null).forEach(c -> categoryNames.put(c.getId(), c.getName()));
        List<AdminGoodsVO> list = result.getRecords().stream().map(g -> toListVO(g, categoryNames)).toList();
        return PageResult.of(result.getTotal(), page, pageSize, list);
    }

    public AdminGoodsDetailVO detail(Long id) {
        Goods goods = require(id);
        AdminGoodsDetailVO vo = new AdminGoodsDetailVO();
        vo.setId(goods.getId());
        vo.setCategoryId(goods.getCategoryId());
        vo.setName(goods.getName());
        vo.setSubtitle(goods.getSubtitle());
        vo.setCover(goods.getCover());
        vo.setVideoUrl(goods.getVideoUrl());
        vo.setPrice(goods.getPrice());
        vo.setOriginPrice(goods.getOriginPrice());
        vo.setTags(goods.getTags());
        vo.setDetail(goods.getDetail());
        vo.setSort(goods.getSort());
        vo.setStatus(goods.getStatus());
        vo.setImages(goodsImageMapper.selectList(new LambdaQueryWrapper<GoodsImage>()
                        .eq(GoodsImage::getGoodsId, id).orderByAsc(GoodsImage::getSort))
                .stream().map(GoodsImage::getUrl).toList());
        vo.setSkus(goodsSkuMapper.selectList(new LambdaQueryWrapper<GoodsSku>()
                        .eq(GoodsSku::getGoodsId, id).orderByAsc(GoodsSku::getId))
                .stream().map(s -> {
                    AdminSkuReq sku = new AdminSkuReq();
                    sku.setId(s.getId());
                    sku.setSpec(s.getSpec());
                    sku.setPrice(s.getPrice());
                    sku.setStock(s.getStock());
                    sku.setStatus(s.getStatus());
                    return sku;
                }).toList());
        return vo;
    }

    @Transactional
    public Long save(AdminGoodsReq req) {
        Category category = categoryMapper.selectById(req.getCategoryId());
        if (category == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "分类不存在");
        }
        Goods goods = req.getId() == null ? new Goods() : require(req.getId());
        goods.setCategoryId(req.getCategoryId());
        goods.setName(req.getName());
        goods.setSubtitle(req.getSubtitle());
        goods.setCover(req.getCover());
        goods.setVideoUrl(req.getVideoUrl() == null || req.getVideoUrl().isBlank() ? null : req.getVideoUrl());
        goods.setPrice(req.getPrice());
        goods.setOriginPrice(req.getOriginPrice());
        goods.setTags(req.getTags());
        goods.setDetail(req.getDetail());
        goods.setSort(req.getSort() == null ? 0 : req.getSort());
        goods.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        if (req.getId() == null) {
            goods.setSales(0);
            goodsMapper.insert(goods);
        } else {
            goodsMapper.updateById(goods);
        }
        Long goodsId = goods.getId();
        syncImages(goodsId, req.getImages());
        syncSkus(goodsId, req.getSkus());
        return goodsId;
    }

    @Transactional
    public void updateStatus(Long id, Integer status) {
        if (status == null || status < 0 || status > 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "状态只能是 1 上架 或 0 下架");
        }
        Goods goods = require(id);
        goods.setStatus(status);
        goodsMapper.updateById(goods);
    }

    @Transactional
    public void delete(Long id) {
        require(id);
        goodsMapper.deleteById(id);
        goodsImageMapper.delete(new LambdaQueryWrapper<GoodsImage>().eq(GoodsImage::getGoodsId, id));
        goodsSkuMapper.delete(new LambdaQueryWrapper<GoodsSku>().eq(GoodsSku::getGoodsId, id));
    }

    private void syncImages(Long goodsId, List<String> urls) {
        goodsImageMapper.delete(new LambdaQueryWrapper<GoodsImage>().eq(GoodsImage::getGoodsId, goodsId));
        if (urls == null) {
            return;
        }
        for (int i = 0; i < urls.size(); i++) {
            if (urls.get(i) == null || urls.get(i).isBlank()) {
                continue;
            }
            GoodsImage image = new GoodsImage();
            image.setGoodsId(goodsId);
            image.setUrl(urls.get(i));
            image.setSort(i);
            goodsImageMapper.insert(image);
        }
    }

    private void syncSkus(Long goodsId, List<AdminSkuReq> skus) {
        // 按 id 增量更新：购物车和订单里存着 sku_id，整体删了重建会让老引用失效
        List<GoodsSku> existing = goodsSkuMapper.selectList(new LambdaQueryWrapper<GoodsSku>()
                .eq(GoodsSku::getGoodsId, goodsId));
        Map<Long, GoodsSku> byId = new HashMap<>();
        existing.forEach(s -> byId.put(s.getId(), s));

        Set<Long> keep = new HashSet<>();
        if (skus != null) {
            for (AdminSkuReq line : skus) {
                GoodsSku sku = line.getId() == null ? null : byId.get(line.getId());
                if (sku == null) {
                    // 传了不存在的 id 视作新增，避免前端改了行号后丢规格
                    sku = new GoodsSku();
                    sku.setGoodsId(goodsId);
                }
                sku.setSpec(line.getSpec());
                sku.setPrice(line.getPrice());
                sku.setStock(line.getStock());
                sku.setStatus(line.getStatus() == null ? 1 : line.getStatus());
                if (sku.getId() == null) {
                    goodsSkuMapper.insert(sku);
                } else {
                    goodsSkuMapper.updateById(sku);
                }
                keep.add(sku.getId());
            }
        }
        for (GoodsSku old : existing) {
            if (!keep.contains(old.getId())) {
                goodsSkuMapper.deleteById(old.getId());
            }
        }
    }

    private Goods require(Long id) {
        Goods goods = goodsMapper.selectById(id);
        if (goods == null) {
            throw new BusinessException(ErrorCode.GOODS_NOT_FOUND);
        }
        return goods;
    }

    private AdminGoodsVO toListVO(Goods g, Map<Long, String> categoryNames) {
        AdminGoodsVO vo = new AdminGoodsVO();
        vo.setId(g.getId());
        vo.setCategoryId(g.getCategoryId());
        vo.setCategoryName(categoryNames.get(g.getCategoryId()));
        vo.setName(g.getName());
        vo.setCover(g.getCover());
        vo.setPrice(g.getPrice());
        vo.setSales(g.getSales());
        vo.setStatus(g.getStatus());
        vo.setSort(g.getSort());
        vo.setStock(goodsSkuMapper.selectList(new LambdaQueryWrapper<GoodsSku>()
                        .eq(GoodsSku::getGoodsId, g.getId())).stream()
                .map(GoodsSku::getStock).filter(Objects::nonNull).mapToInt(Integer::intValue).sum());
        return vo;
    }
}



