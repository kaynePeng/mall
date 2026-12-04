package com.mall.service.cart.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.dto.CartAddReq;
import com.mall.dto.CartItemVO;
import com.mall.dto.CartUpdateReq;
import com.mall.entity.Cart;
import com.mall.entity.Goods;
import com.mall.entity.GoodsSku;
import com.mall.mapper.CartMapper;
import com.mall.mapper.GoodsMapper;
import com.mall.mapper.GoodsSkuMapper;
import com.mall.service.cart.CartService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 购物车：服务端按商品与规格的实际价格组装条目，不信任前端传的价格。
 */
@Service
public class CartServiceImpl implements CartService {

    private static final int MAX_QUANTITY = 99;

    private final CartMapper cartMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsSkuMapper goodsSkuMapper;

    public CartServiceImpl(CartMapper cartMapper, GoodsMapper goodsMapper, GoodsSkuMapper goodsSkuMapper) {
        this.cartMapper = cartMapper;
        this.goodsMapper = goodsMapper;
        this.goodsSkuMapper = goodsSkuMapper;
    }

    public List<CartItemVO> list(Long userId) {
        List<Cart> rows = cartMapper.selectList(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, userId)
                .orderByDesc(Cart::getId));
        if (rows.isEmpty()) {
            return List.of();
        }
        Map<Long, Goods> goodsMap = goodsMapper.selectBatchIds(
                        rows.stream().map(Cart::getGoodsId).distinct().toList())
                .stream().collect(Collectors.toMap(Goods::getId, Function.identity()));
        List<Long> skuIds = rows.stream().map(Cart::getSkuId).filter(java.util.Objects::nonNull).distinct().toList();
        Map<Long, GoodsSku> skuMap = skuIds.isEmpty()
                ? Map.of()
                : goodsSkuMapper.selectBatchIds(skuIds).stream()
                        .collect(Collectors.toMap(GoodsSku::getId, Function.identity()));

        List<CartItemVO> result = new ArrayList<>(rows.size());
        for (Cart row : rows) {
            Goods goods = goodsMap.get(row.getGoodsId());
            if (goods == null || goods.getStatus() == null || goods.getStatus() != 1) {
                // 商品已下架：跳过，由前端按实际返回渲染，避免整页报错
                continue;
            }
            GoodsSku sku = row.getSkuId() == null ? null : skuMap.get(row.getSkuId());
            CartItemVO vo = new CartItemVO();
            vo.setId(String.valueOf(row.getId()));
            vo.setGoodsId(String.valueOf(goods.getId()));
            vo.setSkuId(row.getSkuId() == null ? null : String.valueOf(row.getSkuId()));
            vo.setName(goods.getName());
            vo.setCover(goods.getCover());
            vo.setSpec(sku == null ? null : sku.getSpec());
            vo.setPrice(sku == null ? goods.getPrice() : sku.getPrice());
            vo.setQuantity(row.getQuantity());
            vo.setStock(sku == null ? null : sku.getStock());
            vo.setChecked(row.getChecked() != null && row.getChecked() == 1);
            result.add(vo);
        }
        return result;
    }

    public String add(Long userId, CartAddReq req) {
        Goods goods = goodsMapper.selectById(req.getGoodsId());
        if (goods == null || goods.getStatus() == null || goods.getStatus() != 1) {
            throw new BusinessException(ErrorCode.GOODS_NOT_FOUND);
        }
        Integer quantity = req.getQuantity() == null ? 1 : req.getQuantity();
        GoodsSku sku = null;
        if (req.getSkuId() != null) {
            sku = goodsSkuMapper.selectById(req.getSkuId());
            if (sku == null || !sku.getGoodsId().equals(goods.getId())) {
                throw new BusinessException(ErrorCode.SKU_NOT_FOUND);
            }
        }
        // 同商品同规格只累加数量；sku_id 为 NULL 时唯一键不生效，必须在这里查重
        Cart exist = cartMapper.selectOne(new LambdaQueryWrapper<Cart>()
                .eq(Cart::getUserId, userId)
                .eq(Cart::getGoodsId, goods.getId())
                .eq(req.getSkuId() != null, Cart::getSkuId, req.getSkuId())
                .isNull(req.getSkuId() == null, Cart::getSkuId)
                .last("limit 1"));
        if (exist != null) {
            int target = exist.getQuantity() + quantity;
            checkQuantity(goods, sku, target);
            exist.setQuantity(target);
            cartMapper.updateById(exist);
            return String.valueOf(exist.getId());
        }
        checkQuantity(goods, sku, quantity);
        Cart cart = new Cart();
        cart.setUserId(userId);
        cart.setGoodsId(goods.getId());
        cart.setSkuId(sku == null ? null : sku.getId());
        cart.setQuantity(quantity);
        cart.setChecked(1);
        cartMapper.insert(cart);
        return String.valueOf(cart.getId());
    }

    public void update(Long userId, Long id, CartUpdateReq req) {
        Cart cart = requireOwned(userId, id);
        if (req.getQuantity() != null) {
            Goods goods = goodsMapper.selectById(cart.getGoodsId());
            GoodsSku sku = cart.getSkuId() == null ? null : goodsSkuMapper.selectById(cart.getSkuId());
            if (goods == null) {
                throw new BusinessException(ErrorCode.GOODS_NOT_FOUND);
            }
            checkQuantity(goods, sku, req.getQuantity());
            cart.setQuantity(req.getQuantity());
        }
        if (req.getChecked() != null) {
            cart.setChecked(req.getChecked() ? 1 : 0);
        }
        cartMapper.updateById(cart);
    }

    public void remove(Long userId, Long id) {
        Cart cart = requireOwned(userId, id);
        cartMapper.deleteById(cart.getId());
    }

    private void checkQuantity(Goods goods, GoodsSku sku, int quantity) {
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "数量需在 1-" + MAX_QUANTITY + " 之间");
        }
        if (sku == null) {
            return;
        }
        if (sku.getStatus() == null || sku.getStatus() != 1) {
            throw new BusinessException(ErrorCode.SKU_NOT_FOUND);
        }
        if (quantity > (sku.getStock() == null ? 0 : sku.getStock())) {
            throw new BusinessException(ErrorCode.GOODS_STOCK_NOT_ENOUGH);
        }
    }

    private Cart requireOwned(Long userId, Long id) {
        Cart cart = cartMapper.selectById(id);
        if (cart == null || !cart.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "购物车记录不存在");
        }
        return cart;
    }
}
