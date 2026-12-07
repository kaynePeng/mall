package com.mall.service.user.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.enums.CouponStatus;
import com.mall.common.PageResult;
import com.mall.dto.user.AddressReq;
import com.mall.dto.user.AddressVO;
import com.mall.dto.marketing.CouponVO;
import com.mall.dto.goods.GoodsVO;
import com.mall.dto.user.UserVO;
import com.mall.dto.user.UserAssetsVO;
import com.mall.dto.user.PointsLogVO;
import com.mall.dto.user.MemberLevelVO;
import com.mall.entity.user.Address;
import com.mall.entity.user.Favorite;
import com.mall.entity.goods.Goods;
import com.mall.entity.user.PointsAccount;
import com.mall.entity.user.PointsLog;
import com.mall.entity.user.User;
import com.mall.entity.user.UserCoupon;
import com.mall.mapper.user.AddressMapper;
import com.mall.mapper.user.FavoriteMapper;
import com.mall.mapper.goods.GoodsMapper;
import com.mall.mapper.user.UserCouponMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.mapper.user.PointsAccountMapper;
import com.mall.mapper.user.PointsLogMapper;
import com.mall.service.goods.GoodsService;
import com.mall.service.member.MemberLevelService;
import com.mall.service.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户域：资料、收货地址、优惠券。所有读写都限定在当前登录用户范围内。
 */
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final AddressMapper addressMapper;
    private final UserCouponMapper couponMapper;
    private final FavoriteMapper favoriteMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsService goodsService;
    private final PointsAccountMapper pointsAccountMapper;
    private final PointsLogMapper pointsLogMapper;
    private final MemberLevelService memberLevelService;

    public UserVO profile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_DISABLED);
        }
        UserVO vo = new UserVO();
        vo.setId(String.valueOf(user.getId()));
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setPhone(user.getPhone());
        return vo;
    }

    @Transactional
    public void updateBirthday(Long userId, LocalDate birthday) {
        if (birthday == null || birthday.isAfter(LocalDate.now().minusYears(1))) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请填写真实的生日");
        }
        User patch = new User();
        patch.setId(userId);
        patch.setBirthday(birthday);
        userMapper.updateById(patch);
    }

    public UserAssetsVO assets(Long userId) {
        PointsAccount account = pointsAccountMapper.selectOne(new LambdaQueryWrapper<PointsAccount>()
                .eq(PointsAccount::getUserId, userId).last("limit 1"));
        long couponCount = couponMapper.selectCount(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId)
                .eq(UserCoupon::getStatus, CouponStatus.VALID.getCode())
                .gt(UserCoupon::getEndTime, LocalDateTime.now()));
        UserAssetsVO vo = new UserAssetsVO();
        vo.setPoints(account == null || account.getPoints() == null ? 0 : account.getPoints());
        vo.setCouponCount((int) couponCount);
        MemberLevelVO level = memberLevelService.current(userId);
        vo.setMemberLevel(level.getLevel());
        vo.setMemberLevelName(level.getLevelName());
        vo.setGrowthValue(level.getGrowthValue());
        vo.setNextLevelName(level.getNextLevelName());
        vo.setNextLevelGrowth(level.getNextLevelGrowth());
        vo.setGrowthProgress(level.getGrowthProgress());
        vo.setPointsRate(level.getPointsRate());
        vo.setDiscountRate(level.getDiscountRate());
        vo.setFreeShipping(level.getFreeShipping());
        vo.setBenefitDesc(level.getBenefitDesc());
        return vo;
    }

    public List<PointsLogVO> pointsLogs(Long userId) {
        return pointsLogMapper.selectList(new LambdaQueryWrapper<PointsLog>()
                        .eq(PointsLog::getUserId, userId)
                        .orderByDesc(PointsLog::getId)
                        .last("limit 50"))
                .stream().map(log -> {
                    PointsLogVO vo = new PointsLogVO();
                    vo.setId(String.valueOf(log.getId()));
                    vo.setChangePoints(log.getChangePoints());
                    vo.setType(log.getType());
                    vo.setRemark(log.getRemark());
                    vo.setCreateTime(log.getCreateTime());
                    return vo;
                }).toList();
    }

    public List<AddressVO> listAddresses(Long userId) {
        return addressMapper.selectList(new LambdaQueryWrapper<Address>()
                        .eq(Address::getUserId, userId)
                        .orderByDesc(Address::getIsDefault)
                        .orderByDesc(Address::getId))
                .stream().map(this::toAddressVO).toList();
    }

    @Transactional
    public AddressVO saveAddress(Long userId, AddressReq req) {
        Address entity = new Address();
        entity.setUserId(userId);
        entity.setName(req.getName());
        entity.setPhone(req.getPhone());
        entity.setProvince(req.getProvince());
        entity.setCity(req.getCity());
        entity.setDistrict(req.getDistrict());
        entity.setDetail(req.getDetail());
        entity.setIsDefault(Boolean.TRUE.equals(req.getIsDefault()) ? 1 : 0);

        if (req.getId() != null) {
            Address exist = addressMapper.selectById(req.getId());
            if (exist == null || !exist.getUserId().equals(userId)) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "地址不存在");
            }
            entity.setId(exist.getId());
        }
        if (entity.getIsDefault() == 1) {
            clearDefault(userId);
        }
        if (req.getId() != null) {
            addressMapper.updateById(entity);
        } else {
            addressMapper.insert(entity);
        }
        return toAddressVO(entity);
    }

    public void deleteAddress(Long userId, Long id) {
        Address exist = addressMapper.selectById(id);
        if (exist == null || !exist.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "地址不存在");
        }
        addressMapper.deleteById(id);
    }

    public List<CouponVO> listCoupons(Long userId, String status) {
        LocalDateTime now = LocalDateTime.now();
        LambdaQueryWrapper<UserCoupon> query = new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId);
        // 库里没有定时任务把过期券刷成 expired，过期是实时算的，
        // 所以过滤必须带时间条件，否则已过期的券会被查进「可使用」
        if (CouponStatus.VALID.getCode().equals(status)) {
            query.eq(UserCoupon::getStatus, CouponStatus.VALID.getCode()).gt(UserCoupon::getEndTime, now);
        } else if (CouponStatus.EXPIRED.getCode().equals(status)) {
            query.and(w -> w.eq(UserCoupon::getStatus, CouponStatus.EXPIRED.getCode())
                    .or(x -> x.eq(UserCoupon::getStatus, CouponStatus.VALID.getCode()).le(UserCoupon::getEndTime, now)));
        } else if (status != null && !status.isBlank()) {
            query.eq(UserCoupon::getStatus, status);
        }
        query.orderByAsc(UserCoupon::getEndTime);
        List<UserCoupon> rows = couponMapper.selectList(query);
        return rows.stream().map(c -> {
            CouponVO vo = new CouponVO();
            vo.setId(String.valueOf(c.getId()));
            vo.setTitle(c.getTitle());
            vo.setDiscount(c.getDiscount());
            vo.setThreshold(c.getThreshold());
            vo.setStartAt(c.getStartTime());
            vo.setEndAt(c.getEndTime());
            // 过期券实时判一次，避免依赖定时任务
            String state = CouponStatus.VALID.getCode().equals(c.getStatus()) && c.getEndTime().isBefore(now)
                    ? CouponStatus.EXPIRED.getCode() : c.getStatus();
            vo.setStatus(state);
            return vo;
        }).toList();
    }

    public boolean isFavorited(Long userId, Long goodsId) {
        return favoriteMapper.selectCount(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getGoodsId, goodsId)) > 0;
    }

    public void favorite(Long userId, Long goodsId) {
        Goods goods = goodsMapper.selectById(goodsId);
        if (goods == null || goods.getStatus() == null || goods.getStatus() != 1) {
            throw new BusinessException(ErrorCode.GOODS_NOT_FOUND);
        }
        favoriteMapper.revive(userId, goodsId);
    }

    public void unfavorite(Long userId, Long goodsId) {
        favoriteMapper.delete(new LambdaQueryWrapper<Favorite>()
                .eq(Favorite::getUserId, userId)
                .eq(Favorite::getGoodsId, goodsId));
    }

    public PageResult<GoodsVO> pageFavorites(Long userId, int page, int pageSize) {
        Page<Favorite> result = favoriteMapper.selectPage(new Page<>(page, pageSize),
                new LambdaQueryWrapper<Favorite>()
                        .eq(Favorite::getUserId, userId)
                        .orderByDesc(Favorite::getId));
        List<GoodsVO> list = result.getRecords().stream()
                .map(f -> goodsMapper.selectById(f.getGoodsId()))
                .filter(g -> g != null && g.getStatus() != null && g.getStatus() == 1)
                .map(goodsService::toGoodsVO)
                .toList();
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(), list);
    }

    public AddressVO detailAddress(Long userId, Long id) {
        Address address = addressMapper.selectById(id);
        if (address == null || !address.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "地址不存在");
        }
        return toAddressVO(address);
    }

    private void clearDefault(Long userId) {
        List<Address> defaults = addressMapper.selectList(new LambdaQueryWrapper<Address>()
                .eq(Address::getUserId, userId)
                .eq(Address::getIsDefault, 1));
        defaults.forEach(a -> {
            a.setIsDefault(0);
            addressMapper.updateById(a);
        });
    }

    private AddressVO toAddressVO(Address a) {
        AddressVO vo = new AddressVO();
        vo.setId(String.valueOf(a.getId()));
        vo.setName(a.getName());
        vo.setPhone(a.getPhone());
        vo.setProvince(a.getProvince());
        vo.setCity(a.getCity());
        vo.setDistrict(a.getDistrict());
        vo.setDetail(a.getDetail());
        vo.setIsDefault(a.getIsDefault() != null && a.getIsDefault() == 1);
        return vo;
    }
}
