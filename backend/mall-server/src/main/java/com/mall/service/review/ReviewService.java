package com.mall.service.review;

import com.mall.dto.GoodsReviewVO;
import com.mall.dto.ReviewSubmitReq;

public interface ReviewService {

    void submit(Long userId, ReviewSubmitReq req);

    GoodsReviewVO listByGoods(Long goodsId);
}
