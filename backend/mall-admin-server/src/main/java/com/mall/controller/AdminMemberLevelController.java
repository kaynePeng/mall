package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.member.MemberLevelRuleReq;
import com.mall.dto.member.MemberLevelRuleVO;
import com.mall.security.RequirePerm;
import com.mall.service.member.MemberLevelRuleService;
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

@Tag(name = "管理后台-会员等级规则")
@RestController
@RequestMapping("/api/admin/member-levels")
@RequirePerm("mall:member")
@RequiredArgsConstructor
public class AdminMemberLevelController {

    private final MemberLevelRuleService memberLevelRuleService;

    @Operation(summary = "等级规则列表")
    @GetMapping
    public Result<List<MemberLevelRuleVO>> list() {
        return Result.ok(memberLevelRuleService.list());
    }

    @Operation(summary = "修改等级规则")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody MemberLevelRuleReq req) {
        memberLevelRuleService.update(id, req);
        return Result.ok();
    }
}