package com.mall.service.review.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.ImageCsv;
import com.mall.dto.goods.GoodsReviewVO;
import com.mall.dto.goods.ReviewSubmitReq;
import com.mall.dto.goods.ReviewVO;
import com.mall.entity.order.Order;
import com.mall.entity.order.OrderItem;
import com.mall.entity.goods.Review;
import com.mall.entity.user.User;
import com.mall.mapper.order.OrderItemMapper;
import com.mall.mapper.order.OrderMapper;
import com.mall.mapper.goods.ReviewMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.service.review.ReviewService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private static final String STATUS_COMPLETED = "completed";

    private final ReviewMapper reviewMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final UserMapper userMapper;


    @Transactional
    public void submit(Long userId, ReviewSubmitReq req) {
        Order order = orderMapper.selectById(req.getOrderId());
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        }
        if (!STATUS_COMPLETED.equals(order.getStatus())) {
            throw new BusinessException(ErrorCode.ORDER_STATUS_ILLEGAL, "订单完成后才能评价");
        }
        OrderItem item = orderItemMapper.selectById(req.getOrderItemId());
        if (item == null || !item.getOrderId().equals(order.getId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "订单行不属于该订单");
        }
        if (reviewMapper.selectCount(new LambdaQueryWrapper<Review>()
                .eq(Review::getOrderItemId, item.getId())) > 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "该商品已评价，不能重复评价");
        }
        Review review = new Review();
        review.setUserId(userId);
        review.setOrderId(order.getId());
        review.setOrderItemId(item.getId());
        review.setGoodsId(item.getGoodsId());
        review.setRating(req.getRating());
        review.setContent(req.getContent().trim());
        review.setImages(ImageCsv.normalize(req.getImages(), 6));
        review.setIsAnonymous(Boolean.TRUE.equals(req.getAnonymous()) ? 1 : 0);
        review.setStatus(1);
        reviewMapper.insert(review);
    }

    public GoodsReviewVO listByGoods(Long goodsId) {
        List<Review> rows = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getGoodsId, goodsId)
                .eq(Review::getStatus, 1)
                .orderByDesc(Review::getId)
                .last("limit 20"));
        Map<Long, User> users = rows.isEmpty() ? Map.of() : userMapper.selectBatchIds(
                        rows.stream().map(Review::getUserId).distinct().toList())
                .stream().collect(Collectors.toMap(User::getId, Function.identity()));
        GoodsReviewVO vo = new GoodsReviewVO();
        List<Review> rated = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getGoodsId, goodsId).eq(Review::getStatus, 1)
                .select(Review::getRating));
        vo.setTotal((long) rated.size());
        vo.setAverage(Math.round(rated.stream().mapToInt(Review::getRating).average().orElse(0) * 10) / 10.0);
        vo.setList(rows.stream().map(r -> {
            ReviewVO item = new ReviewVO();
            item.setId(r.getId());
            item.setRating(r.getRating());
            item.setContent(r.getContent());
            item.setImages(ImageCsv.parse(r.getImages()));
            item.setReply(r.getReply());
            item.setCreatedAt(r.getCreateTime());
            // 匿名评价不对外暴露昵称与头像，后台仍保留真实用户便于追责
            boolean anonymous = r.getIsAnonymous() != null && r.getIsAnonymous() == 1;
            item.setAnonymous(anonymous);
            User user = users.get(r.getUserId());
            if (anonymous) {
                item.setNickname("匿名用户");
            } else if (user != null) {
                item.setNickname(user.getNickname());
                item.setAvatar(user.getAvatar());
            }
            return item;
        }).toList());
        return vo;
    }
}
