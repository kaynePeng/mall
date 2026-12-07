package com.mall.service.member.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.PageResult;
import com.mall.common.enums.MemberOrderStatus;
import com.mall.common.enums.SubscriptionStatus;
import com.mall.dto.member.MemberRevenueVO;
import com.mall.dto.member.MemberSubscriptionVO;
import com.mall.entity.member.MemberOrder;
import com.mall.entity.member.MemberSubscription;
import com.mall.entity.user.User;
import com.mall.mapper.member.MemberOrderMapper;
import com.mall.mapper.member.MemberSubscriptionMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.service.member.AdminMemberSubscriptionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminMemberSubscriptionServiceImpl implements AdminMemberSubscriptionService {

    private final MemberSubscriptionMapper subscriptionMapper;
    private final MemberOrderMapper memberOrderMapper;
    private final UserMapper userMapper;

    public PageResult<MemberSubscriptionVO> page(int page, int size, String status, String keyword) {
        List<Long> matchedUserIds = null;
        if (keyword != null && !keyword.isBlank()) {
            String key = keyword.trim();
            matchedUserIds = userMapper.selectList(new LambdaQueryWrapper<User>()
                            .like(User::getNickname, key).or().like(User::getPhone, key))
                    .stream().map(User::getId).toList();
            if (matchedUserIds.isEmpty()) {
                return PageResult.of(0, page, size, List.of());
            }
        }
        Page<MemberSubscription> result = subscriptionMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<MemberSubscription>()
                        .eq(status != null && !status.isBlank(), MemberSubscription::getStatus, status)
                        .in(matchedUserIds != null, MemberSubscription::getUserId, matchedUserIds)
                        .orderByDesc(MemberSubscription::getEndTime));
        List<MemberSubscription> subs = result.getRecords();
        Map<Long, User> users = usersOf(subs);
        Map<Long, Integer> paid = paidAmountOf(subs);
        List<MemberSubscriptionVO> list = subs.stream().map(sub -> {
            MemberSubscriptionVO vo = new MemberSubscriptionVO();
            vo.setUserId(sub.getUserId());
            User user = users.get(sub.getUserId());
            vo.setNickname(user == null ? null : user.getNickname());
            vo.setPhone(user == null ? null : user.getPhone());
            vo.setPlanName(sub.getPlanName());
            vo.setStartTime(sub.getStartTime());
            vo.setEndTime(sub.getEndTime());
            vo.setStatus(sub.getStatus());
            vo.setPaidAmount(paid.getOrDefault(sub.getUserId(), 0));
            return vo;
        }).toList();
        return PageResult.of(result.getTotal(), page, size, list);
    }

    public MemberRevenueVO revenue() {
        MemberRevenueVO vo = new MemberRevenueVO();
        vo.setActiveCount(subscriptionMapper.selectCount(new LambdaQueryWrapper<MemberSubscription>()
                .eq(MemberSubscription::getStatus, SubscriptionStatus.ACTIVE.getCode())
                .gt(MemberSubscription::getEndTime, LocalDateTime.now())));
        vo.setTotalRevenue(sumPaid(null));
        vo.setMonthRevenue(sumPaid(YearMonth.now().atDay(1).atStartOfDay()));
        return vo;
    }

    private Integer sumPaid(LocalDateTime from) {
        QueryWrapper<MemberOrder> wrapper = new QueryWrapper<MemberOrder>()
                .select("COALESCE(SUM(amount), 0) AS total")
                .eq("status", MemberOrderStatus.PAID.getCode())
                .ge(from != null, "pay_time", from);
        List<Map<String, Object>> rows = memberOrderMapper.selectMaps(wrapper);
        if (rows.isEmpty() || rows.get(0) == null) {
            return 0;
        }
        Object total = rows.get(0).get("total");
        return total == null ? 0 : ((Number) total).intValue();
    }

    private Map<Long, User> usersOf(List<MemberSubscription> subs) {
        List<Long> ids = subs.stream().map(MemberSubscription::getUserId).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return userMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, Integer> paidAmountOf(List<MemberSubscription> subs) {
        List<Long> ids = subs.stream().map(MemberSubscription::getUserId).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return memberOrderMapper.selectList(new LambdaQueryWrapper<MemberOrder>()
                        .in(MemberOrder::getUserId, ids)
                        .eq(MemberOrder::getStatus, MemberOrderStatus.PAID.getCode()))
                .stream()
                .collect(Collectors.groupingBy(MemberOrder::getUserId, Collectors.summingInt(MemberOrder::getAmount)));
    }
}