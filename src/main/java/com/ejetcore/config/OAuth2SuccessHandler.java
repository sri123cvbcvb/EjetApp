package com.ejetcore.config;



import com.ejetcore.model.GoogleToken;
import com.ejetcore.model.User;
import com.ejetcore.repository.GoogleTokenRepository;
import com.ejetcore.repository.UserRepository;
import com.ejetcore.service.SessionService;
import com.ejetcore.Utilities.CryptoUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientService;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

@Component
public class OAuth2SuccessHandler extends org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GoogleTokenRepository tokenRepository;

    @Autowired
    private SessionService sessionService;

    @Autowired
    private OAuth2AuthorizedClientService authorizedClientService;

    @Value("${aes.secret}")
    private String aesSecret;

    @Value("${app.google.userinfo-url}")
    private String userinfoUrl;

    private RestTemplate rest = new RestTemplate();

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        OAuth2AuthenticationToken oauth2Token = (OAuth2AuthenticationToken) authentication;
        OAuth2User oauth2User = oauth2Token.getPrincipal();
        Map<String, Object> attributes = oauth2User.getAttributes();

        String registrationId = oauth2Token.getAuthorizedClientRegistrationId();
        String principalName = oauth2Token.getName();

        System.out.println("DEBUG: registrationId=" + registrationId + " principalName=" + principalName);
        System.out.println("DEBUG: oauth2 attributes keys=" + attributes.keySet());

        // load the authorized client (reliable way to get the access token)
        OAuth2AuthorizedClient client = authorizedClientService.loadAuthorizedClient(registrationId, principalName);

        String accessToken = null;
        Instant expiresAt = Instant.now().plusSeconds(3600);
        if (client != null && client.getAccessToken() != null) {
            accessToken = client.getAccessToken().getTokenValue();
            if (client.getAccessToken().getExpiresAt() != null) {
                expiresAt = client.getAccessToken().getExpiresAt();
            }
        }

        System.out.println("DEBUG: accessToken present? " + (accessToken != null) + " length=" + (accessToken == null ? 0 : accessToken.length()));
        System.out.println("DEBUG: access token expiresAt=" + expiresAt);

        // get basic profile fields from attributes (fallback)
        String sub = (String) attributes.get("sub");
        String email = (String) attributes.get("email");
        Boolean emailVerified = attributes.get("email_verified") != null ? Boolean.valueOf(attributes.get("email_verified").toString()) : false;
        String name = (String) attributes.get("name");
        String picture = (String) attributes.get("picture");

        // upsert user
        User user = userRepository.findByGoogleSub(sub).orElseGet(() -> {
            User u = new User();
            u.setGoogleSub(sub);
            return u;
        });
        user.setEmail(email);
        user.setEmailVerified(emailVerified);
        user.setName(name);
        user.setPictureUrl(picture);
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
        System.out.println("DEBUG: user saved id=" + user.getId());

        if (accessToken == null) {
            System.out.println("WARN: accessToken was null. Creating session only.");
            String sessionId = sessionService.createSession(user.getId(), sub, expiresAt);
            sessionService.setSessionCookie(response, sessionId);
        } else {
            try {
                System.out.println("DEBUG: encrypting token...");
                String encrypted = CryptoUtil.encrypt(accessToken, aesSecret);
                System.out.println("DEBUG: encrypted token length=" + (encrypted == null ? 0 : encrypted.length()));

                Optional<GoogleToken> opt = tokenRepository.findByUser(user);
                GoogleToken tok = opt.orElseGet(GoogleToken::new);
                tok.setUser(user);
                tok.setAccessExpiresAt(expiresAt);
                tok.setAccessTokenEncrypted(encrypted);
                tokenRepository.save(tok);
                System.out.println("DEBUG: google token saved for userId=" + user.getId());

                String sessionId = sessionService.createSession(user.getId(), sub, tok.getAccessExpiresAt());
                sessionService.setSessionCookie(response, sessionId);
            } catch (Exception ex) {
                System.err.println("ERROR: failed to save/encrypt token: " + ex.getMessage());
                ex.printStackTrace();
                // still create session so user can use the app until you fix encryption
                String sessionId = sessionService.createSession(user.getId(), sub, expiresAt);
                sessionService.setSessionCookie(response, sessionId);
            }
        }

        // redirect to the app
        getRedirectStrategy().sendRedirect(request, response, "/app/home");
    }
}
