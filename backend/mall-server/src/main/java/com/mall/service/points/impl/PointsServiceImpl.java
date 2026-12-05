package com.mall.service.points.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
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
        writeLog(userId, orderId, -points, "spend", remark);
        return points;
    }

    @Transactional
    public void earn(Long userId, int points, Long orderId, String remark) {
        if (points <= 0) {
            return;
        }
        accountMapper.ensureAccount(userId);
        accountMapper.add(userId, points);
        writeLog(userId, orderId, points, "earn", remark);
    }

    @Transactional
    public void refund(Long userId, int points, Long orderId, String remark) {
        if (points <= 0) {
            return;
        }
        accountMapper.ensureAccount(userId);
        accountMapper.add(userId, points);
        writeLog(userId, orderId, points, "refund", remark);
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
