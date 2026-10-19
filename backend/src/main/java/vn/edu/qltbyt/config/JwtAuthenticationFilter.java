package vn.edu.qltbyt.config;

import java.io.IOException;
import java.util.List;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.web.filter.OncePerRequestFilter;
import vn.edu.qltbyt.common.ApiErrors.ErrorBody;
import vn.edu.qltbyt.identity.AuthService;

public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtDecoder decoder; private final AuthService auth; private final ObjectMapper json;
    public JwtAuthenticationFilter(JwtDecoder decoder,AuthService auth,ObjectMapper json) { this.decoder=decoder; this.auth=auth; this.json=json; }
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain) throws ServletException,IOException {
        String header=request.getHeader("Authorization");
        if (header!=null && header.startsWith("Bearer ")) {
            try {
                Jwt jwt=decoder.decode(header.substring(7));
                long id=Long.parseLong(jwt.getSubject());
                Object sessionClaim=jwt.getClaim("sid");
                if (!(sessionClaim instanceof Number)) throw new BadJwtException("Invalid session claim");
                long session=((Number)sessionClaim).longValue();
                var user=auth.current(id,session).orElseThrow(() -> new BadJwtException("Inactive session"));
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(user,null,List.of()));
            } catch (JwtException|IllegalArgumentException|NullPointerException ex) {
                SecurityContextHolder.clearContext();
                response.setStatus(401); response.setContentType("application/json;charset=UTF-8");
                json.writeValue(response.getOutputStream(),new ErrorBody("UNAUTHORIZED","Phiên không hợp lệ hoặc đã hết hạn.",java.util.Map.of())); return;
            }
        }
        chain.doFilter(request,response);
    }
}
