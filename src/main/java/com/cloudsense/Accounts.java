package com.cloudsense;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class Accounts implements UserDetailsService, ApplicationRunner {
    record Profile(String username, String role) {}
    record Account(String username, String role, OffsetDateTime joined) {}

    private final JdbcClient db;
    private final PasswordEncoder encoder;
    private final String adminPassword;

    Accounts(JdbcClient db, PasswordEncoder encoder, @Value("${ADMIN_PASSWORD}") String adminPassword) {
        this.db = db;
        this.encoder = encoder;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminPassword.isBlank() || adminPassword.length() < 12 || adminPassword.length() > 128) {
            throw new IllegalStateException("ADMIN_PASSWORD must be 12 to 128 characters");
        }
        db.sql("""
                INSERT INTO cloudsense.accounts (username, password_hash, role)
                VALUES ('admin', ?, 'ADMIN') ON CONFLICT (username) DO NOTHING
                """).param(encoder.encode(adminPassword)).update();
    }

    void register(String username, String password) {
        String name = username.toLowerCase(Locale.ROOT);
        if (name.equals("admin")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
        int inserted = db.sql("""
                INSERT INTO cloudsense.accounts (username, password_hash, role)
                VALUES (?, ?, 'DEVELOPER') ON CONFLICT (username) DO NOTHING
                """).param(name).param(encoder.encode(password)).update();
        if (inserted == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT);
        }
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        return db.sql("SELECT username, password_hash, role FROM cloudsense.accounts WHERE username = ?")
                .param(username.toLowerCase(Locale.ROOT))
                .query((row, index) -> User.withUsername(row.getString("username"))
                        .password(row.getString("password_hash")).roles(row.getString("role")).build())
                .optional().orElseThrow(() -> new UsernameNotFoundException("Unknown account"));
    }

    List<Account> list() {
        return db.sql("SELECT username, role, created_at AS joined FROM cloudsense.accounts ORDER BY username")
                .query(Account.class).list();
    }
}
