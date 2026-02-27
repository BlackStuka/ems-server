package com.blackstuka.ems.utils;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.auth0.jwt.interfaces.JWTVerifier;
import com.blackstuka.ems.entity.User;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class JwtUtil {
    // 密钥，实际开发中应放在配置文件或环境变量中
    private static final String SECRET = "BlackStuka_EMS_Secret_Key_2026";
    // 过期时间：12小时 (毫秒)
    private static final long EXPIRATION = 12 * 60 * 60 * 1000L;

    /**
     * 生成 Token
     */
    public static String createToken(User user) {
        Map<String, Object> header = new HashMap<>();
        header.put("alg", "HS256");
        header.put("typ", "JWT");

        return JWT.create()
                .withHeader(header)
                .withClaim("userId", user.getUserId())
                .withClaim("username", user.getUsername())
                .withClaim("role", user.getRole())
                .withExpiresAt(new Date(System.currentTimeMillis() + EXPIRATION))
                .sign(Algorithm.HMAC256(SECRET));
    }

    /**
     * 验证 Token 并获取用户信息（如果验证失败会抛出异常）
     */
    public static Map<String, Object> verifyToken(String token) {
        JWTVerifier verifier = JWT.require(Algorithm.HMAC256(SECRET)).build();
        DecodedJWT jwt = verifier.verify(token);

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", jwt.getClaim("userId").asInt());
        claims.put("username", jwt.getClaim("username").asString());
        claims.put("role", jwt.getClaim("role").asInt());
        return claims;
    }
}