package ro.upt.ssd.restaurant.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import ro.upt.ssd.restaurant.entity.User;
import ro.upt.ssd.restaurant.exceptions.AccountAccessException;
import ro.upt.ssd.restaurant.exceptions.InvalidTokenException;
import ro.upt.ssd.restaurant.service.UserService;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

public class FirebaseTokenFilter extends OncePerRequestFilter {
    private static final String BEARER = "Bearer ";

    private final TokenVerifier tokenVerifier;
    private final UserService userService;

    public FirebaseTokenFilter(TokenVerifier tokenVerifier, UserService userService) {
        this.tokenVerifier = tokenVerifier;
        this.userService = userService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith(BEARER)) {
            chain.doFilter(request, response);
            return;
        }

        User user;
        try {
            VerifiedToken token = tokenVerifier.verify(header.substring(BEARER.length()).trim());
            user = userService.findOrCreate(token);
        } catch (InvalidTokenException e) {
            writeError(response, HttpStatus.UNAUTHORIZED, e.getMessage());
            return;
        } catch (AccountAccessException e) {
            writeError(response, HttpStatus.FORBIDDEN, e.getMessage());
            return;
        }

        AuthUser authUser = new AuthUser(user.getId(), user.getFirebaseUid(), user.getEmail(), user.getRole());
        List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(authUser, null, authorities);
        SecurityContextHolder.getContext().setAuthentication(authentication);

        chain.doFilter(request, response);
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write("{\"time\":\"" + LocalDateTime.now() + "\",\"errorMessage\":\"" + message + "\"}");
    }
}
