package com.mall.service.storage.impl;

import com.mall.common.BusinessException;
import com.mall.common.ErrorCode;
import com.mall.dto.storage.UploadVO;
import com.mall.service.storage.MinioStorageService;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.SetBucketPolicyArgs;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/**
 * 素材上传落 MinIO。启动时建桶并设为公开只读，商品图/视频才能被小程序直接访问。
 */
@Service
public class MinioStorageServiceImpl implements MinioStorageService {

    private static final Logger log = LoggerFactory.getLogger(MinioStorageServiceImpl.class);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final MinioClient client;
    private final String bucket;
    private final String publicBaseUrl;

    public MinioStorageServiceImpl(@Value("${app.minio.endpoint}") String endpoint,
                               @Value("${app.minio.access-key}") String accessKey,
                               @Value("${app.minio.secret-key}") String secretKey,
                               @Value("${app.minio.bucket:mall}") String bucket,
                               @Value("${app.minio.public-base-url:}") String publicBaseUrl) {
        this.client = MinioClient.builder().endpoint(endpoint)
                .credentials(accessKey, secretKey).build();
        this.bucket = bucket;
        this.publicBaseUrl = publicBaseUrl == null || publicBaseUrl.isBlank()
                ? endpoint + "/" + bucket
                : publicBaseUrl;
    }

    @PostConstruct
    void ensureBucket() {
        try {
            if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
            client.setBucketPolicy(SetBucketPolicyArgs.builder().bucket(bucket).config(publicReadPolicy()).build());
        } catch (Exception e) {
            // 存储不可用不应该拖垮整个服务，上传接口会单独报错
            log.warn("MinIO 初始化失败 endpoint 不可用或凭据错误: {}", e.getMessage());
        }
    }

    public UploadVO upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请选择要上传的文件");
        }
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.')).toLowerCase() : "";
        String objectKey = LocalDate.now().format(DAY) + "/" + UUID.randomUUID().toString().replace("-", "") + ext;
        try (InputStream in = file.getInputStream()) {
            client.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectKey)
                    .stream(in, file.getSize(), -1)
                    .contentType(file.getContentType() == null ? "application/octet-stream" : file.getContentType())
                    .build());
        } catch (Exception e) {
            log.error("上传对象存储失败 objectKey={}", objectKey, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败，请检查对象存储是否可用");
        }
        UploadVO vo = new UploadVO();
        vo.setObjectKey(objectKey);
        vo.setUrl(publicBaseUrl + "/" + objectKey);
        return vo;
    }

    private String publicReadPolicy() {
        return """
                {"Version":"2012-10-17","Statement":[{"Effect":"Allow","Principal":{"AWS":["*"]},
                "Action":["s3:GetObject"],"Resource":["arn:aws:s3:::%s/*"]}]}
                """.formatted(bucket);
    }
}



