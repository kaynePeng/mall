package com.mall.service.member;

import com.mall.dto.user.MemberLevelVO;

public interface MemberLevelService {

    /** 当前等级与升级进度；没账户按普通会员返回，不落库 */
    MemberLevelVO current(Long userId);

    /** 按当前等级把基础积分放大：普通 1 倍、银卡 1.2、金卡 1.5、钻石 2 倍 */
    int pointsForPayment(Long userId, int basePoints);

    /** 按实付金额累加成长值并重算等级，返回最新等级 */
    MemberLevelVO addGrowth(Long userId, int growth);
}
