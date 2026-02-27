package com.blackstuka.ems.service.impl;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@Service
public class FaceServiceImpl {
    public List<Double> getFaceEmbedding(MultipartFile file) {
        RestTemplate restTemplate = new RestTemplate();
        String url = "http://localhost:8000/extract_feature";

        // 封装请求
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", file.getResource());

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);

        HttpEntity<MultiValueMap<String, Object>> requestEntity = new HttpEntity<>(body, headers);

        // 发送并获取 Embedding
        Map response = restTemplate.postForObject(url, requestEntity, Map.class);
        return (List<Double>) response.get("embedding");
    }
}
