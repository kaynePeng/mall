package com.mall.controller;

import com.mall.common.BusinessException;
import com.mall.security.PublicApi;
import com.mall.service.storage.MinioStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * 素材代理读：桶设成私有时，图片地址指向本端点，由服务端凭据回源 MinIO。
 * 未登录也要能看（订单图、评价图都直接放在 img 标签里），所以标 {@link PublicApi}；
 * 防直连靠不暴露 MinIO 端口 + 反向代理侧限流/防盗链。
 */
@Tag(name = "C 端-素材")
@RestController
@RequestMapping("/api/file")
@RequiredArgsConstructor
public class FileController {

    private static final String PREFIX = "/api/file/";
    private static final int BUFFER_SIZE = 8 * 1024;

    private final MinioStorageService storageService;

    @PublicApi
    @Operation(summary = "按对象 key 读取素材（图片、视频）")
    @GetMapping("/**")
    public void get(HttpServletRequest request, HttpServletResponse response) throws Exception {
        String uri = request.getRequestURI();
        String objectKey = URLDecoder.decode(uri.substring(PREFIX.length()), StandardCharsets.UTF_8);
        if (objectKey.isBlank()) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        MinioStorageService.StoredFile file;
        try {
            file = storageService.get(objectKey);
        } catch (BusinessException e) {
            // 图片请求直接给 404，不套 Result JSON
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setContentType(file.contentType() == null ? "application/octet-stream" : file.contentType());
        if (file.size() > 0) {
            response.setContentLengthLong(file.size());
        }
        // 对象 key 带 uuid，内容不会变，允许客户端与 CDN 缓存一天
        response.setHeader("Cache-Control", "public, max-age=86400");
        try (InputStream in = file.stream()) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int read;
            while ((read = in.read(buffer)) != -1) {
                response.getOutputStream().write(buffer, 0, read);
            }
        }
    }
}