package com.mall.service.marketing.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.dto.marketing.AdminSeckillReq;
import com.mall.dto.marketing.AdminSeckillVO;
import com.mall.entity.goods.Goods;
import com.mall.entity.goods.GoodsSku;
import com.mall.entity.marketing.SeckillActivity;
import com.mall.mapper.goods.GoodsMapper;
import com.mall.mapper.goods.GoodsSkuMapper;
import com.mall.mapper.marketing.SeckillActivityMapper;
import com.mall.service.marketing.AdminSeckillService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminSeckillServiceImpl implements AdminSeckillService {

    private final SeckillActivityMapper seckillMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsSkuMapper skuMapper;

    public List<AdminSeckillVO> list() {
        LocalDateTime now = LocalDateTime.now();
        return seckillMapper.selectList(new LambdaQueryWrapper<SeckillActivity>()
                        .orderByDesc(SeckillActivity::getId))
                .stream().map(row -> toVO(row, now)).toList();
    }

    @Transactional
    public Long save(AdminSeckillReq req) {
        Goods goods = goodsMapper.selectById(req.getGoodsId());
        if (goods == null) {
            throw new BusinessException(ErrorCode.GOODS_NOT_FOUND);
        }
        if (req.getSkuId() != null) {
            GoodsSku sku = skuMapper.selectById(req.getSkuId());
            if (sku == null || !sku.getGoodsId().equals(goods.getId())) {
                throw new BusinessException(ErrorCode.SKU_NOT_FOUND);
            }
        }
        if (!req.getStartTime().isBefore(req.getEndTime())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "结束时间必须晚于开始时间");
        }
        if (req.getSeckillPrice() > goods.getPrice()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "秒杀价不能高于商品展示价");
        }
        SeckillActivity entity = req.getId() == null ? new SeckillActivity() : seckillMapper.selectById(req.getId());
        if (entity == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "秒杀活动不存在");
        }
        entity.setGoodsId(goods.getId());
        entity.setSkuId(req.getSkuId());
        entity.setSeckillPrice(req.getSeckillPrice());
        entity.setStock(req.getStock());
        entity.setPerUserLimit(req.getPerUserLimit());
        entity.setStartTime(req.getStartTime());
        entity.setEndTime(req.getEndTime());
        entity.setSort(req.getSort() == null ? 0 : req.getSort());
        entity.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        if (entity.getId() == null) {
            entity.setSold(0);
            seckillMapper.insert(entity);
        } else {
            seckillMapper.updateById(entity);
        }
        return entity.getId();
    }

    @Transactional
    public void updateStatus(Long id, Integer status) {
        SeckillActivity entity = seckillMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "秒杀活动不存在");
        }
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "状态只能是 0 或 1");
        }
        entity.setStatus(status);
        seckillMapper.updateById(entity);
    }

    @Transactional
    public void delete(Long id) {
        SeckillActivity entity = seckillMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "秒杀活动不存在");
        }
        seckillMapper.deleteById(id);
    }

    private AdminSeckillVO toVO(SeckillActivity row, LocalDateTime now) {
        Goods goods = goodsMapper.selectById(row.getGoodsId());
        AdminSeckillVO vo = new AdminSeckillVO();
        vo.setId(String.valueOf(row.getId()));
        vo.setGoodsId(String.valueOf(row.getGoodsId()));
        if (goods != null) {
            vo.setGoodsName(goods.getName());
            vo.setGoodsPrice(goods.getPrice());
        }
        GoodsSku sku = row.getSkuId() == null ? null : skuMapper.selectById(row.getSkuId());
        vo.setSkuId(row.getSkuId() == null ? null : String.valueOf(row.getSkuId()));
        vo.setSkuSpec(sku == null ? null : sku.getSpec());
        vo.setSeckillPrice(row.getSeckillPrice());
        vo.setStock(row.getStock());
        vo.setSold(row.getSold());
        vo.setPerUserLimit(row.getPerUserLimit());
        vo.setStartTime(row.getStartTime());
        vo.setEndTime(row.getEndTime());
        vo.setSort(row.getSort());
        vo.setStatus(row.getStatus());
        if (now.isBefore(row.getStartTime())) {
            vo.setPhase("upcoming");
        } else if (now.isAfter(row.getEndTime())) {
            vo.setPhase("ended");
        } else {
            vo.setPhase("live");
        }
        return vo;
    }
}
