package com.helphub.controller;
import com.helphub.model.AppUser;import com.helphub.repository.AppUserRepository;import com.helphub.security.JwtService;import org.springframework.http.*;import org.springframework.security.crypto.password.PasswordEncoder;import org.springframework.web.bind.annotation.*;import java.util.Map;
@RestController @RequestMapping("/api/auth") @CrossOrigin(origins="http://localhost:5173")
public class AuthController{
 private final AppUserRepository repo;private final PasswordEncoder encoder;private final JwtService jwt;
 public AuthController(AppUserRepository r,PasswordEncoder e,JwtService j){repo=r;encoder=e;jwt=j;}
 @PostMapping("/register") public ResponseEntity<?> register(@RequestBody Map<String,String>b){
 String name=b.getOrDefault("fullName","").trim(),email=b.getOrDefault("email","").trim().toLowerCase(),pw=b.getOrDefault("password",""),role=b.getOrDefault("role","USER").toUpperCase();
 if(name.isBlank()||email.isBlank()||pw.length()<8)return ResponseEntity.badRequest().body(Map.of("message","Enter name, valid email and password with at least 8 characters."));
 if(!role.matches("USER|VOLUNTEER|DONOR|NGO"))return ResponseEntity.badRequest().body(Map.of("message","Admin and Support accounts must be provisioned by an administrator."));
 if(repo.existsByEmail(email))return ResponseEntity.status(409).body(Map.of("message","Email already registered."));
 AppUser u=new AppUser();u.setFullName(name);u.setEmail(email);u.setPassword(encoder.encode(pw));u.setRole(role);repo.save(u);return ResponseEntity.ok(result(u));}
 @PostMapping("/login") public ResponseEntity<?> login(@RequestBody Map<String,String>b){String email=b.getOrDefault("email","").trim().toLowerCase();AppUser u=repo.findByEmail(email).orElse(null);if(u==null||!encoder.matches(b.getOrDefault("password",""),u.getPassword()))return ResponseEntity.status(401).body(Map.of("message","Invalid email or password."));return ResponseEntity.ok(result(u));}
 private Map<String,Object> result(AppUser u){return Map.of("token",jwt.create(u.getEmail(),u.getRole()),"fullName",u.getFullName(),"email",u.getEmail(),"role",u.getRole());}
}
