package com.myweb.backend.utils;

import com.aliyun.oss.*;
import com.myweb.backend.config.OssProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;

@Component
public class Oss {

    @Autowired
    private OssProperties ossProperties;

    private static String ENDPOINT;
    private static String ACCESS_KEY_ID;
    private static String ACCESS_KEY_SECRET;
    private static String BUCKET_NAME;

    @PostConstruct
    public void init() {
        ENDPOINT = ossProperties.getEndpoint();
        ACCESS_KEY_ID = ossProperties.getAccessKeyId();
        ACCESS_KEY_SECRET = ossProperties.getAccessKeySecret();
        BUCKET_NAME = ossProperties.getBucketName();
    }

    public static String getFileUrl(MultipartFile fileupload) throws OSSException, ClientException, IOException {
        String suffix = getSuffix(fileupload);
        OSSClient ossClient = new OSSClient(ENDPOINT, ACCESS_KEY_ID, ACCESS_KEY_SECRET);
        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMddhhmmss");
        String dateString = sdf.format(new Date()) + "." + suffix;
        ossClient.putObject(BUCKET_NAME, dateString, new ByteArrayInputStream(fileupload.getBytes()));
        Date expiration = new Date(new Date().getTime() + 3600L * 1000 * 24 * 365 * 100);
        URL url = ossClient.generatePresignedUrl(BUCKET_NAME, dateString, expiration);
        ossClient.shutdown();
        return url.toString();
    }

    public static String getSuffix(MultipartFile fileupload) {
        String originalFilename = fileupload.getOriginalFilename();
        String suffix = originalFilename.substring(originalFilename.lastIndexOf(".") + 1);
        return suffix;
    }

}
