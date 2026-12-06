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
import com.mall.support.ExcelColumn;
import com.mall.support.ExcelExporter;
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
        Page<User> result = userMapper.selectPage(new Page<>(page, size), filter(keyword, status));
        List<Long> userIds = result.getRecords().stream().map(User::getId).toList();
        Map<Long, MemberAccount> accounts = accounts(userIds);
        return PageResult.of(result.getTotal(), result.getCurrent(), result.getSize(),
                result.getRecords().stream().map(user -> toVO(user, accounts.get(user.getId()))).toList());
    }

    /** 导出与列表同一套筛选，取前 ExcelExporter.MAX_ROWS 条 */
    public byte[] exportExcel(String keyword, Integer status) {
        List<User> users = userMapper.selectPage(new Page<>(1, ExcelExporter.MAX_ROWS), filter(keyword, status))
                .getRecords();
        Map<Long, MemberAccount> accounts = accounts(users.stream().map(User::getId).toList());
        List<AdminMemberVO> rows = users.stream()
                .map(user -> toVO(user, accounts.get(user.getId())))
                .toList();

        List<ExcelColumn<AdminMemberVO>> columns = List.of(
                ExcelColumn.of("用户ID", AdminMemberVO::getId),
                ExcelColumn.of("昵称", AdminMemberVO::getNickname),
                ExcelColumn.of("手机号", AdminMemberVO::getPhone),
                ExcelColumn.of("状态", member -> Integer.valueOf(1).equals(member.getStatus()) ? "正常" : "停用"),
                ExcelColumn.of("会员等级", AdminMemberVO::getLevelName),
                ExcelColumn.of("成长值", AdminMemberVO::getGrowthValue),
                ExcelColumn.of("注册时间", AdminMemberVO::getCreatedAt));
        return ExcelExporter.export("会员", columns, rows);
    }

    private LambdaQueryWrapper<User> filter(String keyword, Integer status) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .eq(status != null, User::getStatus, status)
                .orderByDesc(User::getId);
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            wrapper.and(w -> w.like(User::getNickname, trimmed).or().like(User::getPhone, trimmed));
        }
        return wrapper;
    }

    private Map<Long, MemberAccount> accounts(List<Long> userIds) {
        return userIds.isEmpty() ? Map.of()
                : memberAccountMapper.selectList(new LambdaQueryWrapper<MemberAccount>()
                        .in(MemberAccount::getUserId, userIds))
                .stream().collect(Collectors.toMap(MemberAccount::getUserId, a -> a, (a, b) -> a));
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
