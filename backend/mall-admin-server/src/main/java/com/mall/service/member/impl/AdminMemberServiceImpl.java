package com.mall.service.member.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.PageResult;
import com.mall.dto.user.AdminMemberVO;
import com.mall.entity.user.MemberAccount;
import com.mall.entity.user.User;
import com.mall.mapper.user.MemberAccountMapper;
import com.mall.mapper.user.UserMapper;
import com.mall.service.member.AdminMemberService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AdminMemberServiceImpl implements AdminMemberService {

    private static final String[] LEVEL_NAMES = {"普通会员", "银卡会员", "金卡会员", "钻石会员"};

    private final UserMapper userMapper;
    private final MemberAccountMapper memberAccountMapper;


    public PageResult<AdminMemberVO> page(int page, int size, String keyword, Integer status) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .eq(status != null, User::getStatus, status)
                .orderByDesc(User::getId);
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            wrapper.and(w -> w.like(User::getNickname, trimmed).or().like(User::getPhone, trimmed));
        }
        Page<User> result = userMapper.selectPage(new Page<>(page, size), wrapper);
        List<Long> userIds = result.getRecords().stream().map(User::getId).toList();
        Map<Long, MemberAccount> accounts = userIds.isEmpty() ? Map.of()
                : memberAccountMapper.selectList(new LambdaQueryWrapper<MemberAccount>()
                        .in(MemberAccount::getUserId, userIds))
                .stream().collect(Collectors.toMap(MemberAccount::getUserId, a -> a, (a, b) -> a));
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(),
                result.getRecords().stream().map(user -> toVO(user, accounts.get(user.getId()))).toList());
    }

    @Transactional
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "状态只能是 1 正常 或 0 停用");
        }
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        user.setStatus(status);
        userMapper.updateById(user);
    }

    private AdminMemberVO toVO(User user, MemberAccount account) {
        AdminMemberVO vo = new AdminMemberVO();
        vo.setId(user.getId());
        vo.setNickname(user.getNickname());
        vo.setPhone(user.getPhone());
        vo.setAvatar(user.getAvatar());
        vo.setStatus(user.getStatus());
        vo.setCreatedAt(user.getCreateTime());
        int level = account == null || account.getLevel() == null ? 1 : account.getLevel();
        vo.setLevel(level);
        vo.setLevelName(LEVEL_NAMES[Math.min(Math.max(level, 1), LEVEL_NAMES.length) - 1]);
        vo.setGrowthValue(account == null || account.getGrowthValue() == null ? 0 : account.getGrowthValue());
        return vo;
    }
}
