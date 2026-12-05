package com.mall.service.seckill.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.dto.marketing.SeckillListVO;
import com.mall.dto.marketing.SeckillVO;
import com.mall.entity.goods.Goods;
import com.mall.entity.goods.GoodsSku;
import com.mall.entity.marketing.SeckillActivity;
import com.mall.mapper.goods.GoodsMapper;
import com.mall.mapper.goods.GoodsSkuMapper;
import com.mall.mapper.marketing.SeckillActivityMapper;
import com.mall.service.seckill.SeckillService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SeckillServiceImpl implements SeckillService {

    private final SeckillActivityMapper seckillMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsSkuMapper skuMapper;

    public SeckillListVO list() {
        LocalDateTime now = LocalDateTime.now();
        List<SeckillActivity> rows = seckillMapper.selectList(new LambdaQueryWrapper<SeckillActivity>()
                .eq(SeckillActivity::getStatus, 1)
                .ge(SeckillActivity::getEndTime, now)
                .orderByAsc(SeckillActivity::getSort)
                .orderByAsc(SeckillActivity::getStartTime));
        SeckillListVO result = new SeckillListVO();
        result.setServerTime(now);
        result.setList(rows.stream().map(row -> toVO(row, now)).filter(v -> v != null).toList());
        return result;
    }

    public SeckillVO activeForGoods(Long goodsId) {
        LocalDateTime now = LocalDateTime.now();
        SeckillActivity row = seckillMapper.selectOne(new LambdaQueryWrapper<SeckillActivity>()
                .eq(SeckillActivity::getGoodsId, goodsId)
                .eq(SeckillActivity::getStatus, 1)
                .le(SeckillActivity::getStartTime, now)
                .ge(SeckillActivity::getEndTime, now)
                .gt(SeckillActivity::getStock, 0)
                .orderByAsc(SeckillActivity::getSort)
                .orderByAsc(SeckillActivity::getStartTime)
                .last("limit 1"));
        return row == null ? null : toVO(row, now);
    }

    private SeckillVO toVO(SeckillActivity row, LocalDateTime now) {
        Goods goods = goodsMapper.selectById(row.getGoodsId());
        if (goods == null || goods.getStatus() == null || goods.getStatus() != 1) {
            return null;
        }
        SeckillVO vo = new SeckillVO();
        GoodsSku sku = row.getSkuId() == null ? null : skuMapper.selectById(row.getSkuId());
        if (row.getSkuId() != null && (sku == null || !sku.getGoodsId().equals(goods.getId()))) {
            return null;
        }
        vo.setId(String.valueOf(row.getId()));
        vo.setGoodsId(String.valueOf(goods.getId()));
        vo.setSkuId(row.getSkuId() == null ? null : String.valueOf(row.getSkuId()));
        vo.setName(goods.getName());
        vo.setCover(goods.getCover());
        vo.setSpec(sku == null ? null : sku.getSpec());
        vo.setOriginalPrice(sku == null ? goods.getPrice() : sku.getPrice());
        vo.setSeckillPrice(row.getSeckillPrice());
        vo.setStock(row.getStock());
        vo.setSold(row.getSold());
        vo.setPerUserLimit(row.getPerUserLimit());
        vo.setStartTime(row.getStartTime());
        vo.setEndTime(row.getEndTime());
        if (now.isBefore(row.getStartTime())) {
            vo.setStatus("upcoming");
        } else if (now.isAfter(row.getEndTime())) {
            vo.setStatus("ended");
        } else {
            vo.setStatus("live");
        }
        return vo;
    }
}
