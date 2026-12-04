package com.mall.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mall.audit.TraceIdFilter;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.slf4j.MDC;

/**
 * 统一返回结构：code = 0 成功，非 0 失败。
 * 与前端 utils/request.ts 的约定一致（前端只在 code !== 0 时抛错）。
 */
@Schema(description = "统一返回结构")
@Data
public class Result<T> {

    @Schema(description = "状态码：0 成功，非 0 失败", example = "0")
    private int code;

    @Schema(description = "提示信息", example = "ok")
    private String message;

    @Schema(description = "业务数据，失败时为空")
    private T data;

    @Schema(description = "链路追踪 id，排查日志时搜索该值")
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String traceId;

    private static String currentTraceId() {
        return MDC.get(TraceIdFilter.TRACE_ID);
    }

    public static <T> Result<T> ok() {
        return ok(null);
    }

    public static <T> Result<T> ok(T data) {
        Result<T> r = new Result<>();
        r.code = 0;
        r.message = "ok";
        r.data = data;
        r.traceId = currentTraceId();
        return r;
    }

    public static <T> Result<T> fail(int code, String message) {
        Result<T> r = new Result<>();
        r.code = code;
        r.message = message;
        r.traceId = currentTraceId();
        return r;
    }

    public static <T> Result<T> fail(ErrorCode code) {
        return fail(code.getCode(), code.getDefaultMessage());
    }

    public static <T> Result<T> fail(ErrorCode code, String message) {
        return fail(code.getCode(), message);
    }
}


