package com.mall.service.system.impl;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.PageResult;
import com.mall.dto.system.AdminAccountReq;
import com.mall.dto.system.AdminAccountVO;
import com.mall.entity.system.SysAdmin;
import com.mall.entity.system.SysAdminRole;
import com.mall.entity.system.SysRole;
import com.mall.mapper.system.SysAdminMapper;
import com.mall.mapper.system.SysAdminRoleMapper;
import com.mall.mapper.system.SysRoleMapper;
import com.mall.security.AdminContext;
import com.mall.service.auth.PasswordHasher;
import com.mall.service.system.AdminAccountService;
import com.mall.service.system.AdminUserInfoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 管理后台账号维护。口令沿用 PasswordHasher 的 PBKDF2 摘要，不另起一套；
 * 角色关系存 sys_admin_roles（一个账号可挂多个角色，不挂即超级管理员）。
 */
@Service
@RequiredArgsConstructor
public class AdminAccountServiceImpl implements AdminAccountService {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SysAdminMapper adminMapper;
    private final SysAdminRoleMapper adminRoleMapper;
    private final SysRoleMapper roleMapper;
    private final AdminUserInfoService adminUserInfoService;


    public PageResult<AdminAccountVO> page(long page, long pageSize, String keyword) {
        LambdaQueryWrapper<SysAdmin> w = new LambdaQueryWrapper<SysAdmin>()
                .and(keyword != null && !keyword.isBlank(),
                        q -> q.like(SysAdmin::getUsername, keyword).or().like(SysAdmin::getRealName, keyword))
                .orderByAsc(SysAdmin::getId);
        Page<SysAdmin> p = adminMapper.selectPage(new Page<>(page, pageSize), w);
        // 角色关系一次批量捞回来，避免每条账号单独查一次 sys_admin_roles（原 N+1：pageSize=100 就是 101 条 SQL）
        Map<Long, List<Long>> roleIdsByAdmin = roleIdsOf(p.getRecords().stream().map(SysAdmin::getId).toList());
        List<AdminAccountVO> list = p.getRecords().stream()
                .map(a -> toVO(a, roleIdsByAdmin.getOrDefault(a.getId(), List.of())))
                .toList();
        return PageResult.of(p.getTotal(), page, pageSize, list);
    }

    @Transactional
    public Long save(AdminAccountReq req) {
        boolean creating = req.getId() == null;
        if (creating && (req.getPassword() == null || req.getPassword().isBlank())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "新增账号必须设置口令");
        }
        if (adminMapper.selectCount(new LambdaQueryWrapper<SysAdmin>()
                .eq(SysAdmin::getUsername, req.getUsername())
                .ne(!creating, SysAdmin::getId, req.getId())) > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, "登录名已存在");
        }
        SysAdmin admin = creating ? new SysAdmin() : requireAdmin(req.getId());
        admin.setUsername(req.getUsername());
        admin.setRealName(req.getRealName());
        if (req.getStatus() != null) {
            admin.setStatus(req.getStatus());
        } else if (creating) {
            admin.setStatus(1);
        }
        if (req.getPassword() != null && !req.getPassword().isBlank()) {
            admin.setPassword(PasswordHasher.hash(req.getPassword()));
        }
        if (creating) {
            adminMapper.insert(admin);
        } else {
            adminMapper.updateById(admin);
        }
        if (req.getRoleIds() != null) {
            replaceRoles(admin.getId(), req.getRoleIds());
        }
        // 提交后删 + 1 秒补删，见 AdminUserInfoServiceImpl.evictSafely
        adminUserInfoService.evictAccount(admin.getId());
        return admin.getId();
    }

    public void delete(Long id) {
        if (id.equals(AdminContext.require())) {
            throw new BusinessException(ErrorCode.CONFLICT, "不能删除当前登录的账号");
        }
        SysAdmin admin = requireAdmin(id);
        if (admin.getStatus() != null && admin.getStatus() == 1) {
            // shortcut: 只拦「删掉后一个可用账号都没有」的情况，多管理员场景不做角色隔离
            long active = adminMapper.selectCount(new LambdaQueryWrapper<SysAdmin>().eq(SysAdmin::getStatus, 1));
            if (active <= 1) {
                throw new BusinessException(ErrorCode.CONFLICT, "至少要保留一个可用账号");
            }
        }
        adminMapper.deleteById(id);
        adminRoleMapper.deleteByAdminId(id);
        adminUserInfoService.evictAccount(id);
    }

    /** 覆盖式替换角色：先清旧关系再按新列表写入，只接受库里存在的角色 id */
    private void replaceRoles(Long adminId, List<Long> roleIds) {
        // 关系表必须物理删除，逻辑删除会撞 uk_admin_role（唯一键不含 deleted）
        adminRoleMapper.deleteByAdminId(adminId);
        if (roleIds.isEmpty()) {
            return;
        }
        List<Long> validIds = roleMapper.selectBatchIds(roleIds).stream().map(SysRole::getId).toList();
        for (Long roleId : roleIds) {
            if (!validIds.contains(roleId)) {
                continue;
            }
            SysAdminRole rel = new SysAdminRole();
            rel.setAdminId(adminId);
            rel.setRoleId(roleId);
            adminRoleMapper.insert(rel);
        }
    }

    private SysAdmin requireAdmin(Long id) {
        SysAdmin admin = id == null ? null : adminMapper.selectById(id);
        if (admin == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "账号不存在");
        }
        return admin;
    }

    private AdminAccountVO toVO(SysAdmin admin, List<Long> roleIds) {
        AdminAccountVO vo = new AdminAccountVO();
        vo.setId(admin.getId());
        vo.setUsername(admin.getUsername());
        vo.setRealName(admin.getRealName());
        vo.setStatus(admin.getStatus());
        vo.setRoleIds(roleIds);
        vo.setCreatedAt(admin.getCreateTime() == null ? null : admin.getCreateTime().format(TIME_FMT));
        return vo;
    }

    /** 按账号 id 批量取角色 id，一个 select ... in 解决整页 */
    private Map<Long, List<Long>> roleIdsOf(List<Long> adminIds) {
        if (adminIds.isEmpty()) {
            return Map.of();
        }
        return adminRoleMapper.selectList(Wrappers.<SysAdminRole>lambdaQuery()
                        .in(SysAdminRole::getAdminId, adminIds))
                .stream()
                .collect(Collectors.groupingBy(SysAdminRole::getAdminId,
                        Collectors.mapping(SysAdminRole::getRoleId, Collectors.toList())));
    }
}
