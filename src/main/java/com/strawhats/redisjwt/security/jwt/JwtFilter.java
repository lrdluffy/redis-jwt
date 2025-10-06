package com.strawhats.redisjwt.security.jwt;

import com.strawhats.redisjwt.repository.RedisRepository;
import com.strawhats.redisjwt.security.service.UserDetailsImpl;
import com.strawhats.redisjwt.security.service.UserDetailsServiceImpl;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@RequiredArgsConstructor
@Slf4j
@Component
public class JwtFilter extends OncePerRequestFilter {

    private final JwtUtils jwtUtils;
    private final UserDetailsServiceImpl userDetailsService;
    private final RedisRepository redisRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        log.info("Authentication Filter Called for URI {}", request.getRequestURI());
        try {
            String jwtToken = jwtUtils.getJwtFromHeader(request);
            if (jwtToken != null && jwtUtils.validateJwtToken(jwtToken)) {
                String userName = jwtUtils.getUsernameFromJwtToken(jwtToken);

                if (redisRepository.isBlackListed(jwtToken)) {
                    throw new ServletException("Token is invalidated");
                }

                UserDetailsImpl userDetails = (UserDetailsImpl) userDetailsService.loadUserByUsername(userName);

                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities()
                );
                log.info("Roles from JWT: {}", userDetails.getAuthorities());

                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (UsernameNotFoundException e) {
            log.error("Authentication Filter Failed for URI {}", request.getRequestURI());
        }

        filterChain.doFilter(request,response);
    }
}
