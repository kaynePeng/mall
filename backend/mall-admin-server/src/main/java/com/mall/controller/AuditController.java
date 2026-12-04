package com.mall.controller;

import com.mall.common.PageResult;
import com.mall.common.Result;
import com.mall.dto.SysOperateAuditVO;
import com.mall.service.audit.AuditService;
import com.mall.security.RequirePerm;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理后台-操作审计")
@RestController
@RequestMapping("/api/admin/audits")
@RequirePerm("system:audit:view")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @Operation(summary = "操作审计分页")
    @GetMapping
    public Result<PageResult<SysOperateAuditVO>> page(@RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "10") long size,
                                                      @RequestParam(required = false) String keyword,
                                                      @RequestParam(required = false) String result,
                                                      @RequestParam(required = false) String method,
                                                      @RequestParam(required = false) String platform) {
        return Result.ok(auditService.page(page, size, keyword, result, method, platform));
    }

    @Operation(summary = "审计详情")
    @GetMapping("/{id:\\d+}")
    public Result<SysOperateAuditVO> detail(@PathVariable Long id) {
        SysOperateAuditVO vo = auditService.detail(id);
        if (vo == null) {
            return Result.fail(404, "审计记录不存在");
        }
        return Result.ok(vo);
    }

    /** 删除 months 个月前（默认 6）的记录，返回删除条数 */
    @Operation(summary = "清理审计日志")
    @DeleteMapping("/clean")
    @RequirePerm("system:audit:clean")
    public Result<Integer> clean(@RequestParam(required = false) Integer months) {
        return Result.ok(auditService.cleanBefore(months == null || months < 1 ? 6 : months));
    }
}
