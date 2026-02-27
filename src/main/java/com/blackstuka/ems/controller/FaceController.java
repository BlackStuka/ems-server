package com.blackstuka.ems.controller;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api/face")
public class FaceController {

    private final String PYTHON_SERVICE_URL = "http://localhost:8000/extract_feature";

    @PostMapping("/check")
    public ResponseEntity<?> checkFace(@RequestParam("file") MultipartFile file) {
        try {
            // 1. 准备请求头
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            // 2. 封装 Multipart 请求体
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            // 注意：这里需要将 MultipartFile 转为 Resource 转发
            body.add("file", file.getResource());

            HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

            // 3. 转发给 Python 端 (InsightFace)
            RestTemplate restTemplate = new RestTemplate();
            Map<String, Object> response = restTemplate.postForObject(PYTHON_SERVICE_URL, requestEntity, Map.class);

            // 4. 返回算法结果给前端
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("转发失败: " + e.getMessage());
        }
    }
}