package com.blackstuka.ems.utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;

public class FaceMatchUtil {

    // 计算余弦相似度
    // threshold: 阈值，一般 InsightFace 0.5 以上算同一个人，0.6 非常稳
    public static double cosineSimilarity(List<Double> v1, List<Double> v2) {
        if (v1 == null || v2 == null || v1.size() != v2.size()) {
            return 0.0;
        }
        double dotProduct = 0.0;
        double normA = 0.0;
        double normB = 0.0;
        for (int i = 0; i < v1.size(); i++) {
            dotProduct += v1.get(i) * v2.get(i);
            normA += Math.pow(v1.get(i), 2);
            normB += Math.pow(v2.get(i), 2);
        }
        return dotProduct / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    // 将数据库存的 String 转回 List<Double>
    public static List<Double> parseFeature(String jsonFeature) {
        try {
            return new ObjectMapper().readValue(jsonFeature, new TypeReference<List<Double>>(){});
        } catch (Exception e) {
            return null;
        }
    }
}