package com.mall.service.member;

/**
 * 会员优惠计算：把「等级折扣 + 等级免邮 + 付费卡免邮」这三条规则收在一处。
 * <p>
 * 订单域只关心「这一单能便宜多少钱、免不免运费」，不关心折扣来自成长等级还是付费卡；
 * 以后加会员专享价、等级限购之类，只改这里，不用再动 {@code OrderServiceImpl}。
 */
public interface MemberPricingService {

    /**
     * @param userId         下单用户
     * @param totalAmount    商品金额（分，未扣任何优惠）
     * @param seckillApplied 本单是否走了秒杀价；秒杀不再叠加会员折扣
     */
    Quote quote(Long userId, int totalAmount, boolean seckillApplied);

    /**
     * @param discount     会员折扣金额（分），无折扣为 0
     * @param freeShipping 是否免运费（等级免邮与付费卡免邮任一满足）
     */
    record Quote(int discount, boolean freeShipping) {
    }
}