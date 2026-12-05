package com.mall.service.review.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.ImageCsv;
import com.mall.common.PageResult;
import com.mall.dto.goods.AdminReviewReplyReq;
import com.mall.dto.goods.AdminReviewVO;
import com.mall.entity.goods.Goods;
import com.mall.entity.goods.Review;
import com.mall.entity.user.User;
import com.mall.mapper.goods.GoodsMapper;
import com.mall.mapper.goods.ReviewMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.service.review.AdminReviewService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminReviewServiceImpl implements AdminReviewService {

    private final ReviewMapper reviewMapper;
    private final GoodsMapper goodsMapper;
    private final UserMapper userMapper;


    public PageResult<AdminReviewVO> page(int page, int size, Integer status, String keyword) {
        LambdaQueryWrapper<Review> wrapper = new LambdaQueryWrapper<Review>()
                .eq(status != null, Review::getStatus, status)
                .like(keyword != null && !keyword.isBlank(), Review::getContent,
                        keyword == null ? null : keyword.trim())
                .orderByDesc(Review::getId);
        Page<Review> result = reviewMapper.selectPage(new Page<>(page, size), wrapper);
        List<Review> rows = result.getRecords();
        if (rows.isEmpty()) {
            return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), List.of());
        }
        Map<Long, Goods> goods = goodsMapper.selectBatchIds(rows.stream().map(Review::getGoodsId).distinct().toList())
                .stream().collect(Collectors.toMap(Goods::getId, Function.identity()));
        Map<Long, User> users = userMapper.selectBatchIds(rows.stream().map(Review::getUserId).distinct().toList())
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), rows.stream().map(r -> {
            AdminReviewVO vo = new AdminReviewVO();
            vo.setId(r.getId());
            vo.setGoodsId(r.getGoodsId());
            vo.setGoodsName(goods.containsKey(r.getGoodsId()) ? goods.get(r.getGoodsId()).getName() : null);
            vo.setNickname(users.containsKey(r.getUserId()) ? users.get(r.getUserId()).getNickname() : null);
            vo.setRating(r.getRating());
            vo.setContent(r.getContent());
            vo.setImages(ImageCsv.parse(r.getImages()));
            vo.setAnonymous(r.getIsAnonymous() != null && r.getIsAnonymous() == 1);
            vo.setReply(r.getReply());
            vo.setStatus(r.getStatus());
            vo.setCreatedAt(r.getCreateTime());
            return vo;
        }).toList());
    }

    @Transactional
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "状态只能是 1 显示 或 0 隐藏");
        }
        Review review = requireReview(id);
        review.setStatus(status);
        reviewMapper.updateById(review);
    }

    @Transactional
    public void reply(Long id, AdminReviewReplyReq req) {
        Review review = requireReview(id);
        review.setReply(req.getReply().trim());
        reviewMapper.updateById(review);
    }

    @Transactional
    public void delete(Long id) {
        requireReview(id);
        reviewMapper.deleteById(id);
    }

    private Review requireReview(Long id) {
        Review review = reviewMapper.selectById(id);
        if (review == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "评价不存在");
        }
        return review;
    }
}
