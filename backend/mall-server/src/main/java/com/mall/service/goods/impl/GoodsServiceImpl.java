package com.mall.service.goods.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.PageResult;
import com.mall.dto.BannerVO;
import com.mall.dto.CategoryVO;
import com.mall.dto.GoodsDetailVO;
import com.mall.dto.GoodsVO;
import com.mall.dto.SkuVO;
import com.mall.entity.Banner;
import com.mall.entity.Category;
import com.mall.entity.Goods;
import com.mall.entity.GoodsImage;
import com.mall.entity.GoodsSku;
import com.mall.mapper.BannerMapper;
import com.mall.mapper.CategoryMapper;
import com.mall.mapper.GoodsImageMapper;
import com.mall.mapper.GoodsMapper;
import com.mall.mapper.GoodsSkuMapper;
import com.mall.service.goods.GoodsService;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 商品域：轮播、分类、商品列表与详情。只读，不做库存与价格计算。
 */
@Service
public class GoodsServiceImpl implements GoodsService {

    private final BannerMapper bannerMapper;
    private final CategoryMapper categoryMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsSkuMapper goodsSkuMapper;
    private final GoodsImageMapper goodsImageMapper;

    public GoodsServiceImpl(BannerMapper bannerMapper, CategoryMapper categoryMapper, GoodsMapper goodsMapper,
                        GoodsSkuMapper goodsSkuMapper, GoodsImageMapper goodsImageMapper) {
        this.bannerMapper = bannerMapper;
        this.categoryMapper = categoryMapper;
        this.goodsMapper = goodsMapper;
        this.goodsSkuMapper = goodsSkuMapper;
        this.goodsImageMapper = goodsImageMapper;
    }

    public List<BannerVO> listBanners() {
        List<Banner> rows = bannerMapper.selectList(new LambdaQueryWrapper<Banner>()
                .eq(Banner::getStatus, 1)
                .orderByAsc(Banner::getSort));
        return rows.stream().map(b -> {
            BannerVO vo = new BannerVO();
            vo.setId(String.valueOf(b.getId()));
            vo.setImage(b.getImage());
            vo.setLink(b.getLink());
            return vo;
        }).toList();
    }

    public List<CategoryVO> listCategories() {
        List<Category> rows = categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .eq(Category::getStatus, 1)
                .orderByAsc(Category::getSort));
        List<CategoryVO> roots = new java.util.ArrayList<>();
        java.util.Map<Long, CategoryVO> rootMap = new java.util.HashMap<>();
        for (Category c : rows) {
            CategoryVO vo = toCategoryVO(c, new java.util.ArrayList<>());
            if (c.getParentId() == null || c.getParentId() == 0) {
                roots.add(vo);
                rootMap.put(c.getId(), vo);
            }
        }
        for (Category c : rows) {
            if (c.getParentId() != null && c.getParentId() != 0) {
                CategoryVO parent = rootMap.get(c.getParentId());
                if (parent != null) {
                    parent.getChildren().add(toCategoryVO(c, new java.util.ArrayList<>()));
                }
            }
        }
        return roots;
    }

    private CategoryVO toCategoryVO(Category c, List<CategoryVO> children) {
        CategoryVO vo = new CategoryVO();
        vo.setId(String.valueOf(c.getId()));
        vo.setName(c.getName());
        vo.setIcon(c.getIcon());
        vo.setChildren(children);
        return vo;
    }

    public PageResult<GoodsVO> pageGoods(int page, int pageSize, Long categoryId, String keyword,
                                         String sort, Integer minPrice, Integer maxPrice, boolean onlyStock) {
        List<Long> categoryIds = new java.util.ArrayList<>();
        if (categoryId != null) {
            categoryIds.add(categoryId);
            categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                            .eq(Category::getParentId, categoryId))
                    .forEach(c -> categoryIds.add(c.getId()));
        }
        LambdaQueryWrapper<Goods> q = new LambdaQueryWrapper<Goods>()
                .eq(Goods::getStatus, 1)
                .in(!categoryIds.isEmpty(), Goods::getCategoryId, categoryIds)
                .like(keyword != null && !keyword.isBlank(), Goods::getName, keyword)
                .ge(minPrice != null, Goods::getPrice, minPrice)
                .le(maxPrice != null, Goods::getPrice, maxPrice)
                .inSql(onlyStock, Goods::getId,
                        "SELECT goods_id FROM goods_skus WHERE stock > 0 AND status = 1 AND deleted = 0");
        switch (sort == null ? "default" : sort) {
            case "sales_desc" -> q.orderByDesc(Goods::getSales).orderByDesc(Goods::getId);
            case "price_asc" -> q.orderByAsc(Goods::getPrice).orderByDesc(Goods::getId);
            case "price_desc" -> q.orderByDesc(Goods::getPrice).orderByDesc(Goods::getId);
            default -> q.orderByAsc(Goods::getSort).orderByDesc(Goods::getId);
        }
        Page<Goods> result = goodsMapper.selectPage(new Page<>(page, pageSize), q);
        List<GoodsVO> list = result.getRecords().stream().map(this::toGoodsVO).toList();
        return PageResult.of(result.getTotal(), page, pageSize, list);
    }

    public GoodsDetailVO detail(Long id) {
        Goods goods = goodsMapper.selectById(id);
        if (goods == null || goods.getStatus() == null || goods.getStatus() != 1) {
            throw new BusinessException(ErrorCode.GOODS_NOT_FOUND);
        }
        GoodsDetailVO vo = new GoodsDetailVO();
        vo.setId(String.valueOf(goods.getId()));
        vo.setName(goods.getName());
        vo.setCover(goods.getCover());
        vo.setVideoUrl(goods.getVideoUrl());
        vo.setPrice(goods.getPrice());
        vo.setOriginPrice(goods.getOriginPrice());
        vo.setSales(goods.getSales());
        vo.setTags(splitTags(goods.getTags()));
        vo.setDesc(goods.getDetail());

        vo.setImages(goodsImageMapper.selectList(new LambdaQueryWrapper<GoodsImage>()
                        .eq(GoodsImage::getGoodsId, id)
                        .orderByAsc(GoodsImage::getSort))
                .stream().map(GoodsImage::getUrl).toList());

        vo.setSkus(goodsSkuMapper.selectList(new LambdaQueryWrapper<GoodsSku>()
                        .eq(GoodsSku::getGoodsId, id)
                        .eq(GoodsSku::getStatus, 1)
                        .orderByAsc(GoodsSku::getId))
                .stream().map(s -> {
                    SkuVO sku = new SkuVO();
                    sku.setId(String.valueOf(s.getId()));
                    sku.setSpec(s.getSpec());
                    sku.setPrice(s.getPrice());
                    sku.setStock(s.getStock());
                    return sku;
                }).toList());
        return vo;
    }

    public GoodsVO toGoodsVO(Goods goods) {
        GoodsVO vo = new GoodsVO();
        vo.setId(String.valueOf(goods.getId()));
        vo.setName(goods.getName());
        vo.setCover(goods.getCover());
        vo.setPrice(goods.getPrice());
        vo.setOriginPrice(goods.getOriginPrice());
        vo.setSales(goods.getSales());
        vo.setTags(splitTags(goods.getTags()));
        return vo;
    }

    private List<String> splitTags(String tags) {
        if (tags == null || tags.isBlank()) {
            return List.of();
        }
        return Arrays.stream(tags.split(",")).map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());
    }
}
