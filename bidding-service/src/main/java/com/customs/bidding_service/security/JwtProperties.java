package com.customs.bidding_service.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtProperties {

    @Value("${security.jwt.secret:}")
    private String secret;

    @Value("${JWT_ALGORITHM:HS256}")
    private String algorithm;

    @Value("${JWT_SECRET_BASE64:true}")
    private boolean secretBase64;

    public String getSecret() {
        return secret;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public boolean isSecretBase64() {
        return secretBase64;
    }
}
