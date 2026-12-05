package com.mall.service.cart;

import com.mall.dto.order.CartAddReq;
import com.mall.dto.order.CartItemVO;
import com.mall.dto.order.CartUpdateReq;

import java.util.List;

/**
 * 购物车：加购、改数量、删除，校验库存与上下架状态。
 */
public interface CartService {

    List<CartItemVO> list(Long userId);

    String add(Long userId, CartAddReq req);

    void update(Long userId, Long id, CartUpdateReq req);

    void remove(Long userId, Long id);
}
