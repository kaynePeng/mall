package com.mall.service.storage;

import com.mall.dto.storage.UploadVO;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/**
 * 对象存储：管理后台与 C 端（评价图）共用。当前实现是 MinIO，换 OSS 只需换实现类。
 */
public interface MinioStorageService {

    UploadVO upload(MultipartFile file);

    /** 按对象 key 取流，供 /api/file 代理转发；桶保持私有时靠服务端凭据读 */
    StoredFile get(String objectKey);

    record StoredFile(InputStream stream, String contentType, long size) {
    }
}