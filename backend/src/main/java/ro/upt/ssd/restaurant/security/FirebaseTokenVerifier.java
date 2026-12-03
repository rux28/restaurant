package ro.upt.ssd.restaurant.security;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import ro.upt.ssd.restaurant.exceptions.InvalidTokenException;

@Component
@ConditionalOnProperty(name = "app.firebase.enabled", havingValue = "true", matchIfMissing = true)
public class FirebaseTokenVerifier implements  TokenVerifier
{
    @Autowired
    private FirebaseAuth firebaseAuth;

    @Override
    public VerifiedToken verify(String idToken) {
        try {
            FirebaseToken token = firebaseAuth.verifyIdToken(idToken, true);
            return new VerifiedToken(token.getUid(), token.getEmail(), token.isEmailVerified(), token.getName());
        } catch (FirebaseAuthException | IllegalArgumentException e) {
            throw new InvalidTokenException("Invalid or expired token", e);
        }
    }
}
