package com.mall.service.user;

import com.mall.common.PageResult;
import com.mall.dto.user.AddressReq;
import com.mall.dto.user.AddressVO;
import com.mall.dto.marketing.CouponVO;
import com.mall.dto.goods.GoodsVO;
import com.mall.dto.user.UserVO;
import com.mall.dto.user.UserAssetsVO;
import com.mall.dto.user.PointsLogVO;

import java.time.LocalDate;
import java.util.List;

/**
 * 用户域：个人资料、收货地址、优惠券。
 */
public interface UserService {

    UserVO profile(Long userId);

    /** 设置生日：付费会员生日礼按它触发，只允许一岁以上的日期 */
    void updateBirthday(Long userId, LocalDate birthday);

    UserAssetsVO assets(Long userId);

    List<PointsLogVO> pointsLogs(Long userId);

    List<AddressVO> listAddresses(Long userId);

    AddressVO saveAddress(Long userId, AddressReq req);

    AddressVO detailAddress(Long userId, Long id);

    void deleteAddress(Long userId, Long id);

    List<CouponVO> listCoupons(Long userId, String status);

    boolean isFavorited(Long userId, Long goodsId);

    void favorite(Long userId, Long goodsId);

    void unfavorite(Long userId, Long goodsId);

    PageResult<GoodsVO> pageFavorites(Long userId, int page, int pageSize);
}
