package com.mall.service.user;

import com.mall.common.PageResult;
import com.mall.dto.AddressReq;
import com.mall.dto.AddressVO;
import com.mall.dto.CouponVO;
import com.mall.dto.GoodsVO;
import com.mall.dto.UserVO;
import com.mall.dto.UserAssetsVO;
import com.mall.dto.PointsLogVO;

import java.util.List;

/**
 * 用户域：个人资料、收货地址、优惠券。
 */
public interface UserService {

    UserVO profile(Long userId);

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
