package com.mall.service.review;

import com.mall.common.PageResult;
import com.mall.dto.goods.AdminReviewReplyReq;
import com.mall.dto.goods.AdminReviewVO;

public interface AdminReviewService {

    PageResult<AdminReviewVO> page(int page, int size, Integer status, String keyword);

    void updateStatus(Long id, Integer status);

    void reply(Long id, AdminReviewReplyReq req);

    void delete(Long id);
}
