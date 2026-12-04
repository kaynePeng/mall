package com.mall.service.storage;

import com.mall.dto.UploadVO;
import org.springframework.web.multipart.MultipartFile;

/**
 * 对象存储：管理后台上传图片/视频。当前实现是 MinIO，换 OSS 只需换实现类。
 */
public interface MinioStorageService {

    UploadVO upload(MultipartFile file);
}
