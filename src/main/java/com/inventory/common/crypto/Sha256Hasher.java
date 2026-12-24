package com.inventory.common.crypto;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Component
public class Sha256Hasher {

    public String hash(String value) {
        try{
            MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");
            byte[] valueBytes = value.getBytes(StandardCharsets.UTF_8);
            byte[] digest = messageDigest.digest(valueBytes);
            HexFormat hexFormat = HexFormat.of();
            return hexFormat.formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA256 algorithm is not available", e);
        }
    }
}