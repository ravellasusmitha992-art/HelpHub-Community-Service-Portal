package com.helphub.security;
import jakarta.servlet.*;import jakarta.servlet.http.*;import org.springframework.stereotype.Component;import org.springframework.web.filter.OncePerRequestFilter;import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;import org.springframework.security.core.context.SecurityContextHolder;import org.springframework.security.core.authority.SimpleGrantedAuthority;import java.io.IOException;import java.util.List;
@Component public class JwtFilter extends OncePerRequestFilter{
 private final JwtService jwt;public JwtFilter(JwtService j){jwt=j;}
 protected void doFilterInternal(HttpServletRequest q,HttpServletResponse s,FilterChain c)throws ServletException,IOException{
 String h=q.getHeader("Authorization");if(h!=null&&h.startsWith("Bearer "))try{String email=jwt.email(h.substring(7));var a=new UsernamePasswordAuthenticationToken(email,null,List.of(new SimpleGrantedAuthority("ROLE_USER")));SecurityContextHolder.getContext().setAuthentication(a);}catch(Exception e){SecurityContextHolder.clearContext();}c.doFilter(q,s);}
}
