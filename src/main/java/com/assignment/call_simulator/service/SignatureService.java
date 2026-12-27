package com.assignment.call_simulator.service;



import com.assignment.call_simulator.exception.InvalidSignatureException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Service
public class SignatureService {

    @Value("${webhook.secret}")
    private String secret;

    public void verify(byte[] rawBody, String signature) {

        if (signature == null || !signature.startsWith("sha256=")) {
            throw new InvalidSignatureException();
        }

        try {
            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec key = new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            );

            mac.init(key);

            byte[] calculated = mac.doFinal(rawBody);

            String expectedSignature =
                    "sha256=" + HexFormat.of().formatHex(calculated);

            boolean valid = MessageDigest.isEqual(
                    expectedSignature.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8)
            );

            if (!valid) {
                throw new InvalidSignatureException();
            }

        } catch (InvalidSignatureException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Could not verify webhook signature", ex
            );
        }
    }
}
