package vn.edu.qltbyt.gateway;

import java.io.IOException;
import java.util.*;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component @Order(Ordered.HIGHEST_PRECEDENCE)
public class ProxyBoundary extends OncePerRequestFilter {
    private boolean discarded(String name){String key=name.toLowerCase(Locale.ROOT);return key.equals("forwarded")||key.startsWith("x-forwarded-")||key.equals("cookie");}
    @Override protected void doFilterInternal(HttpServletRequest request,HttpServletResponse response,FilterChain chain)throws ServletException,IOException{
        response.setHeader("X-QLTBYT-Gateway","1");response.setHeader("Cache-Control","no-store");
        chain.doFilter(new HttpServletRequestWrapper(request){
            @Override public String getHeader(String name){return discarded(name)?null:super.getHeader(name);}
            @Override public Enumeration<String> getHeaders(String name){return discarded(name)?Collections.emptyEnumeration():super.getHeaders(name);}
            @Override public Enumeration<String> getHeaderNames(){return Collections.enumeration(Collections.list(super.getHeaderNames()).stream().filter(n->!discarded(n)).toList());}
            @Override public Cookie[] getCookies(){return null;}
        },response);
    }
}
