package com.mall.service.storage;

import com.mall.dto.storage.UploadVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 对象存储：管理后台与 C 端（评价图）共用。当前实现是 MinIO，换 OSS 只需换实现类。
 */
public interface MinioStorageService {

    UploadVO upload(MultipartFile file);
}
