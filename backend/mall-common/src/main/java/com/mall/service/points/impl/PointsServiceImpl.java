package com.mall.service.points.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.PointsLogType;
import com.mall.entity.user.PointsAccount;
import com.mall.entity.user.PointsLog;
import com.mall.mapper.user.PointsAccountMapper;
import com.mall.mapper.user.PointsLogMapper;
import com.mall.service.points.PointsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PointsServiceImpl implements PointsService {

    private final PointsAccountMapper accountMapper;
    private final PointsLogMapper logMapper;

    public int balance(Long userId) {
        PointsAccount account = accountMapper.selectOne(new LambdaQueryWrapper<PointsAccount>()
                .eq(PointsAccount::getUserId, userId).last("limit 1"));
        return account == null || account.getPoints() == null ? 0 : account.getPoints();
    }

    @Transactional
    public int deduct(Long userId, int points, Long orderId, String remark) {
        if (points <= 0) {
            return 0;
        }
        if (accountMapper.deduct(userId, points) == 0) {
            throw new BusinessException(ErrorCode.ORDER_POINTS_NOT_ENOUGH);
        }
        writeLog(userId, orderId, -points, PointsLogType.SPEND.getCode(), remark);
        return points;
    }

    @Transactional
    public void earn(Long userId, int points, Long orderId, String remark) {
        if (points <= 0) {
            return;
        }
        accountMapper.ensureAccount(userId);
        accountMapper.add(userId, points);
        writeLog(userId, orderId, points, PointsLogType.EARN.getCode(), remark);
    }

    @Transactional
    public void refund(Long userId, int points, Long orderId, String remark) {
        if (points <= 0) {
            return;
        }
        accountMapper.ensureAccount(userId);
        accountMapper.add(userId, points);
        writeLog(userId, orderId, points, PointsLogType.REFUND.getCode(), remark);
    }

    @Transactional
    public int earned(Long userId, Long orderId) {
        return logMapper.selectList(new LambdaQueryWrapper<PointsLog>()
                        .eq(PointsLog::getUserId, userId)
                        .eq(PointsLog::getOrderId, orderId)
                        .eq(PointsLog::getType, PointsLogType.EARN.getCode()))
                .stream()
                .mapToInt(log -> log.getChangePoints() == null ? 0 : log.getChangePoints())
                .sum();
    }

    @Transactional
    public int revoke(Long userId, int points, Long orderId, String remark) {
        int actual = Math.min(points, Math.max(balance(userId), 0));
        if (actual <= 0) {
            return 0;
        }
        // 余额可能已被别处花掉，这里允许不足额扣回，不能把余额扣成负数
        if (accountMapper.deduct(userId, actual) == 0) {
            return 0;
        }
        writeLog(userId, orderId, -actual, PointsLogType.REVOKE.getCode(), remark);
        return actual;
    }

    private void writeLog(Long userId, Long orderId, int change, String type, String remark) {
        PointsLog log = new PointsLog();
        log.setUserId(userId);
        log.setOrderId(orderId);
        log.setChangePoints(change);
        log.setType(type);
        log.setRemark(remark);
        logMapper.insert(log);
    }
}
