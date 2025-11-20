package com.ejetcore.service;

import com.ejetcore.model.GoogleToken;
import com.ejetcore.model.User;
import com.ejetcore.repository.GoogleTokenRepository;
import com.ejetcore.Utilities.CryptoUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class TokenService {
    @Autowired
    private GoogleTokenRepository tokenRepository;

    @Value("${aes.secret}")
    private String aesSecret;

    public Optional<String> getAccessToken(User user) {
        Optional<GoogleToken> opt = tokenRepository.findByUser(user);
        if (opt.isEmpty()) return Optional.empty();
        GoogleToken tok = opt.get();
        try {
            String plain = CryptoUtil.decrypt(tok.getAccessTokenEncrypted(), aesSecret);
            return Optional.of(plain);
        } catch (Exception e) {
            e.printStackTrace();
            return Optional.empty();
        }
    }
}