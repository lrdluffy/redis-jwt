package com.strawhats.redisjwt.security.jwt;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SecurityException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.security.Key;
import java.util.Date;

@Slf4j
@Component
public class JwtUtils {

    @Value("${spring.application.jwt.expiration.time.ms}")
    private Long jwtExpirationTimeMs;

    @Value("${spring.application.jwt.secret}")
    private String jwtSecret;

    public String getJwtFromHeader(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            String token = bearerToken.substring(7);
            return token;
        }
        return null;
    }

    public String generateJwtFromUserName(String userName) {
        return Jwts.builder()
                .subject(userName)
                .issuedAt(new Date())
                .expiration(new Date(new Date().getTime() + jwtExpirationTimeMs))
                .signWith(key())
                .compact();
    }

    private String generateJwtFromUserDetails(UserDetails userDetails) {
        String userName = userDetails.getUsername();
        return generateJwtFromUserName(userName);
    }

    private Key key() {
        return Keys.hmacShaKeyFor(Decoders.BASE64.decode(jwtSecret));
    }

    public String getUsernameFromJwtToken(String jwtToken) {
        return Jwts.parser()
                .verifyWith((SecretKey) key())
                .build()
                .parseSignedClaims(jwtToken)
                .getPayload()
                .getSubject();
    }

    public Boolean validateJwtToken(String jwtToken) {
        try {
            log.info("Validating jwt token");
            Jwts.parser().verifyWith((SecretKey) key()).build().parseClaimsJws(jwtToken);
            return true;
        } catch (ExpiredJwtException e) {
            log.error("Expired JWT Token");
        } catch (UnsupportedJwtException e) {
            log.error("Unsupported JWT Token");
        } catch (MalformedJwtException e) {
            log.error("Malformed JWT Token");
        } catch (SecurityException e) {
            log.error("Security Exception");
        } catch (IllegalArgumentException e) {
            log.error("Invalid JWT Token");
        }
        return false;
    }

    public Date getExpirationDateFromJwtToken(String jwtToken) {
        return Jwts.parser()
                .verifyWith((SecretKey) key())
                .build()
                .parseSignedClaims(jwtToken)
                .getPayload()
                .getExpiration();
    }
}
