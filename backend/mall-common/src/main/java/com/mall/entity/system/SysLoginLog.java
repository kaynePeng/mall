package com.mall.entity.system;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 登录日志：只追加，不做逻辑删除。
 */
@Data
@TableName("sys_login_logs")
public class SysLoginLog {

    @TableId(type = IdType.AUTO)
    @Schema(description = "主键")
    private Long id;

    /** 端：admin 管理后台 / mall 小程序与 H5 */
    @Schema(description = "端：admin 管理后台 / mall 小程序与H5")
    private String platform;

    @Schema(description = "登录名")
    private String username;

    @Schema(description = "姓名")
    private String realName;

    @Schema(description = "客户端 IP")
    private String ip;

    @Schema(description = "登录地点（未接 IP 库，暂为空）")
    private String location;

    @Schema(description = "浏览器/客户端 UA")
    private String userAgent;

    /** 成功 / 失败 */
    @Schema(description = "结果：成功/失败")
    private String result;

    @Schema(description = "结果说明/失败原因")
    private String message;

    @Schema(description = "登录时间")
    private LocalDateTime loginTime;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;
}