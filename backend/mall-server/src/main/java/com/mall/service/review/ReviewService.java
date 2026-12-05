package com.mall.service.review;

import com.mall.dto.goods.GoodsReviewVO;
import com.mall.dto.goods.ReviewSubmitReq;

public interface ReviewService {

    void submit(Long userId, ReviewSubmitReq req);

    GoodsReviewVO listByGoods(Long goodsId);
}
