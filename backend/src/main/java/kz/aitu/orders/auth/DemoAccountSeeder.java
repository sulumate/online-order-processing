package kz.aitu.orders.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "orderflow.demo.seed-users", havingValue = "true", matchIfMissing = true)
public class DemoAccountSeeder implements ApplicationRunner {
    private final UserAccountRepository accounts;
    private final PasswordEncoder passwords;
    private final String customerPassword;
    private final String adminPassword;

    public DemoAccountSeeder(
            UserAccountRepository accounts,
            PasswordEncoder passwords,
            @Value("${orderflow.demo.customer-password}") String customerPassword,
            @Value("${orderflow.demo.admin-password}") String adminPassword
    ) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.customerPassword = customerPassword;
        this.adminPassword = adminPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        createIfMissing("student@orderflow.dev", "Student Customer", customerPassword, Role.CUSTOMER);
        createIfMissing("admin@orderflow.dev", "Demo Administrator", adminPassword, Role.ADMIN);
    }

    private void createIfMissing(String email, String name, String password, Role role) {
        if (!accounts.existsByEmailIgnoreCase(email)) {
            accounts.save(new UserAccount(email, name, passwords.encode(password), role));
        }
    }
}

