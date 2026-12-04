package com.mall.service.user.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.PageResult;
import com.mall.dto.AddressReq;
import com.mall.dto.AddressVO;
import com.mall.dto.CouponVO;
import com.mall.dto.GoodsVO;
import com.mall.dto.UserVO;
import com.mall.entity.Address;
import com.mall.entity.Favorite;
import com.mall.entity.Goods;
import com.mall.entity.User;
import com.mall.entity.UserCoupon;
import com.mall.mapper.AddressMapper;
import com.mall.mapper.FavoriteMapper;
import com.mall.mapper.GoodsMapper;
import com.mall.mapper.UserCouponMapper;
import com.mall.mapper.UserMapper;
import com.mall.service.goods.GoodsService;
import com.mall.service.user.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户域：资料、收货地址、优惠券。所有读写都限定在当前登录用户范围内。
 */
@Service
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final AddressMapper addressMapper;
    private final UserCouponMapper couponMapper;
    private final FavoriteMapper favoriteMapper;
    private final GoodsMapper goodsMapper;
    private final GoodsService goodsService;

    public UserServiceImpl(UserMapper userMapper, AddressMapper addressMapper, UserCouponMapper couponMapper,
                           FavoriteMapper favoriteMapper, GoodsMapper goodsMapper, GoodsService goodsService) {
        this.userMapper = userMapper;
        this.addressMapper = addressMapper;
        this.couponMapper = couponMapper;
        this.favoriteMapper = favoriteMapper;
        this.goodsMapper = goodsMapper;
        this.goodsService = goodsService;
    }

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
        List<UserCoupon> rows = couponMapper.selectList(new LambdaQueryWrapper<UserCoupon>()
                .eq(UserCoupon::getUserId, userId)
                .eq(status != null && !status.isBlank(), UserCoupon::getStatus, status)
                .orderByAsc(UserCoupon::getEndTime));
        return rows.stream().map(c -> {
            CouponVO vo = new CouponVO();
            vo.setId(String.valueOf(c.getId()));
            vo.setTitle(c.getTitle());
            vo.setDiscount(c.getDiscount());
            vo.setThreshold(c.getThreshold());
            vo.setStartAt(c.getStartTime());
            vo.setEndAt(c.getEndTime());
            // 过期券实时判一次，避免依赖定时任务
            String state = "valid".equals(c.getStatus()) && c.getEndTime().isBefore(now) ? "expired" : c.getStatus();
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
