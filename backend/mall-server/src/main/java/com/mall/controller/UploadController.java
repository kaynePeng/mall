package com.mall.controller;

import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.common.Result;
import com.mall.dto.storage.UploadVO;
import com.mall.service.storage.MinioStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "C 端-上传")
@RestController
@RequestMapping("/api/upload")
@RequiredArgsConstructor
public class UploadController {

    /** 评价凭证图单张上限，与功能设计说明书一致 */
    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024L;

    private final MinioStorageService storageService;

    @Operation(summary = "上传图片（评价凭证），返回可直接落库的地址")
    @PostMapping
    public Result<UploadVO> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择要上传的图片");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "只支持上传图片");
        }
        if (file.getSize() > MAX_IMAGE_SIZE) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "单张图片不能超过 5MB");
        }
        return Result.ok(storageService.upload(file));
    }
}