package campus.training;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.lang.annotation.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.Locale;
import javax.crypto.SecretKey;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import static campus.training.Contracts.*;
import static campus.training.Model.*;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface AllowRoles { Role[] value(); }

record Actor(Long id, Role role) {
    static final String ATTRIBUTE = "training.actor";
}

@Service
class Accounts {
    private static final Logger log = LoggerFactory.getLogger(Accounts.class);

    private final Users users;
    private final SecretKey key;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    Accounts(Users users, @Value("${training.jwt-key}") String secret) {
        this.users = users;
        key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
    }

    Profile register(Register input) {
        checkPassword(input.password());
        var user = new User();
        user.username = input.username().toLowerCase(Locale.ROOT);
        user.displayName = input.displayName().strip();
        user.passwordHash = encoder.encode(input.password());
        user.role = Role.STUDENT;
        user.enabled = true;
        users.insert(user);
        log.info("register success userId={} username={}", user.id, user.username);
        return Profile.from(user);
    }

    Session login(Login input) {
        if (input.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            log.warn("login rejected username={} reason=password_too_long", input.username());
            throw Api.unauthorized();
        }
        var username = input.username().strip().toLowerCase(Locale.ROOT);
        var user = users.selectOne(new QueryWrapper<User>().eq("username", username));
        if (user == null || !user.enabled || user.passwordHash == null || !encoder.matches(input.password(), user.passwordHash)) {
            log.warn("login failed username={} reason={}", username, failureReason(user));
            throw Api.unauthorized();
        }
        Instant now = Instant.now();
        String token = Jwts.builder().issuer("t53-training").subject(user.id.toString())
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(8 * 3600)))
                .signWith(key).compact();
        log.info("login success userId={} role={}", user.id, user.role);
        return new Session(token, Profile.from(user));
    }

    Actor authenticate(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            log.warn("authentication rejected reason=missing_bearer_token");
            throw Api.unauthorized();
        }
        long id;
        try {
            var jwt = Jwts.parser().verifyWith(key).requireIssuer("t53-training").build()
                    .parseSignedClaims(authorization.substring(7));
            id = Long.parseLong(jwt.getPayload().getSubject());
        } catch (JwtException | IllegalArgumentException error) {
            log.warn("authentication rejected reason=invalid_token type={}", error.getClass().getSimpleName());
            throw Api.unauthorized();
        }
        var user = users.selectById(id);
        if (user == null || !user.enabled) {
            log.warn("authentication rejected userId={} reason=account_unavailable", id);
            throw Api.unauthorized();
        }
        return new Actor(user.id, user.role);
    }

    Profile profile(Actor actor) { return Profile.from(users.selectById(actor.id())); }

    void initializeDemoAccounts(String password) {
        if (password.isBlank()) return;
        checkPassword(password);
        int updated = users.update(null, new UpdateWrapper<User>().isNull("password_hash").set("password_hash", encoder.encode(password)));
        log.info("demo accounts initialised updated={}", updated);
    }

    private String failureReason(User user) {
        if (user == null) return "unknown_user";
        if (!user.enabled) return "account_disabled";
        if (user.passwordHash == null) return "no_credential";
        return "bad_credential";
    }

    private void checkPassword(String password) {
        int bytes = password.getBytes(StandardCharsets.UTF_8).length;
        if (bytes < 10 || bytes > 72) throw Api.invalid("密码需为 10 至 72 字节");
    }
}

@Configuration
class WebConfiguration implements WebMvcConfigurer {
    private final Accounts accounts;

    WebConfiguration(Accounts accounts) { this.accounts = accounts; }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                if (!(handler instanceof HandlerMethod method)) return true;
                Actor actor = accounts.authenticate(request.getHeader("Authorization"));
                var required = method.getMethodAnnotation(AllowRoles.class);
                if (required != null && !Arrays.asList(required.value()).contains(actor.role())) throw Api.forbidden();
                request.setAttribute(Actor.ATTRIBUTE, actor);
                return true;
            }
        }).addPathPatterns("/api/**").excludePathPatterns("/api/auth/register", "/api/auth/login", "/api/health", "/api/ready");
    }
}

@Configuration
class TrainingConfiguration {
    @Bean
    MybatisPlusInterceptor pagination() {
        var interceptor = new MybatisPlusInterceptor();
        var pagination = new PaginationInnerInterceptor(DbType.MYSQL);
        pagination.setMaxLimit(100L);
        interceptor.addInnerInterceptor(pagination);
        return interceptor;
    }

    @Bean
    ApplicationRunner demoSeed(Accounts accounts, @Value("${training.demo-password}") String password) {
        return args -> accounts.initializeDemoAccounts(password);
    }

    @Bean
    OpenAPI openApi() {
        return new OpenAPI().info(new Info().title("校园实训任务管理平台").version("v1"))
                .components(new Components().addSecuritySchemes("JWT", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("JWT"));
    }
}
