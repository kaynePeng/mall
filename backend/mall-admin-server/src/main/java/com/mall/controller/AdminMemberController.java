package com.mall.controller;

import lombok.RequiredArgsConstructor;
import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.user.AdminMemberVO;
import com.mall.security.RequirePerm;
import com.mall.service.member.AdminMemberService;
import com.mall.support.ExcelResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@Tag(name = "管理后台-会员")
@RestController
@RequestMapping("/api/admin/members")
@RequirePerm("mall:member")
@RequiredArgsConstructor
public class AdminMemberController {

    private final AdminMemberService adminMemberService;


    @Operation(summary = "会员分页列表")
    @GetMapping
    public Result<PageResult<AdminMemberVO>> page(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "10") int size,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) Integer status) {
        return Result.ok(adminMemberService.page(page, Math.min(Math.max(size, 1), 100), keyword, status));
    }

    @Operation(summary = "导出会员 Excel（按当前筛选条件）")
    @GetMapping("/export")
    public ResponseEntity<byte[]> export(@RequestParam(required = false) String keyword,
                                         @RequestParam(required = false) Integer status) {
        return ExcelResponse.of(adminMemberService.exportExcel(keyword, status),
                "会员导出_" + LocalDate.now());
    }

    @Operation(summary = "启用/停用会员")
    @PutMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @RequestParam Integer status) {
        adminMemberService.updateStatus(id, status);
        return Result.ok();
    }
}
