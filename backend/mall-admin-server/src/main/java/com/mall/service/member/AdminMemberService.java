package com.mall.service.member;

import com.mall.common.PageResult;
import com.mall.dto.user.AdminMemberVO;

/**
 * 管理端会员（C 端用户）查询与启停。
 */
public interface AdminMemberService {

    PageResult<AdminMemberVO> page(int page, int size, String keyword, Integer status);

    void updateStatus(Long id, Integer status);

    /** 按当前筛选条件导出 .xlsx（上限 ExcelExporter.MAX_ROWS 条） */
    byte[] exportExcel(String keyword, Integer status);
}
