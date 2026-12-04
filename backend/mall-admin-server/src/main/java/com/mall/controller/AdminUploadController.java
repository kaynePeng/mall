package com.mall.controller;

import com.mall.common.Result;
import com.mall.dto.UploadVO;
import com.mall.service.storage.MinioStorageService;
import com.mall.security.RequirePerm;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "管理后台-上传")
@RestController
@RequestMapping("/api/admin/upload")
public class AdminUploadController {

    private final MinioStorageService storageService;

    public AdminUploadController(MinioStorageService storageService) {
        this.storageService = storageService;
    }

    @Operation(summary = "上传图片或视频，返回可直接落库的地址")
    @RequirePerm({"mall:goods", "mall:category", "mall:banner"})
    @PostMapping
    public Result<UploadVO> upload(@RequestParam("file") MultipartFile file) {
        return Result.ok(storageService.upload(file));
    }
}




