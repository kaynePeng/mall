package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.member.MemberPlanReq;
import com.mall.dto.member.MemberPlanVO;
import com.mall.security.RequirePerm;
import com.mall.service.member.MemberPlanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "管理后台-付费会员套餐")
@RestController
@RequestMapping("/api/admin/member-plans")
@RequirePerm("mall:member")
@RequiredArgsConstructor
public class AdminMemberPlanController {

    private final MemberPlanService memberPlanService;

    @Operation(summary = "套餐列表（含下架）")
    @GetMapping
    public Result<List<MemberPlanVO>> list() {
        return Result.ok(memberPlanService.list(false));
    }

    @Operation(summary = "修改套餐")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody MemberPlanReq req) {
        memberPlanService.update(id, req);
        return Result.ok();
    }
}