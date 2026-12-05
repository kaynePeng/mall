package com.mall.service.seckill;

import com.mall.dto.marketing.SeckillListVO;
import com.mall.dto.marketing.SeckillVO;

public interface SeckillService {

    SeckillListVO list();

    /** 商品详情页查当前进行中的秒杀，没有则返回 null */
    SeckillVO activeForGoods(Long goodsId);
}
