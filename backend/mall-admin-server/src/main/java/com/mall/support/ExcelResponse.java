package com.mall.support;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.nio.charset.StandardCharsets;

/**
 * 导出接口统一响应：.xlsx 二进制 + RFC 5987 文件名，中文文件名在浏览器里也能正常落地。
 */
public final class ExcelResponse {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private ExcelResponse() {
    }

    public static ResponseEntity<byte[]> of(byte[] data, String basename) {
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(basename + ".xlsx", StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(XLSX)
                .body(data);
    }
}