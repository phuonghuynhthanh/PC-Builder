package iuh.fit.nhom1.n1_18ctt_be.config;

import iuh.fit.nhom1.n1_18ctt_be.models.User;
import iuh.fit.nhom1.n1_18ctt_be.models.Role;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.RoleType;
import iuh.fit.nhom1.n1_18ctt_be.models.enums.UserStatus;
import iuh.fit.nhom1.n1_18ctt_be.repository.RoleRepository;
import iuh.fit.nhom1.n1_18ctt_be.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.demo-data.enabled", havingValue = "true")
public class DemoDataInitializer implements ApplicationRunner {

    private static final List<String> ADMIN_ACCOUNTS = List.of("admin", "admin2");
    private static final List<String> EMPLOYEE_ACCOUNTS = List.of("employee");
    private static final List<String> CUSTOMER_ACCOUNTS = List.of(
            "user",
            "customer1@example.com",
            "customer2@example.com",
            "customer3@example.com",
            "customer4@example.com",
            "customer5@example.com",
            "customer6@example.com",
            "customer7@example.com",
            "customer8@example.com"
    );

    private final DataSource dataSource;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.demo.admin-password:}")
    private String adminPassword;

    @Value("${app.demo.employee-password:}")
    private String employeePassword;

    @Value("${app.demo.customer-password:}")
    private String customerPassword;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        seedDatabaseWhenEmpty();
        ensurePortfolioAccounts();
        rotateSeededPasswords();
    }

    /**
     * Keeps a small set of named accounts available for portfolio demos even
     * when the database was populated previously and the original accounts
     * were removed. Their passwords still come only from environment settings.
     */
    private void ensurePortfolioAccounts() {
        ensurePortfolioAccount("admin", "Quản trị viên Demo", "0900000001", RoleType.ADMIN, adminPassword);
        ensurePortfolioAccount("employee", "Nhân viên Demo", "0920000001", RoleType.EMPLOYEE, employeePassword);
        ensurePortfolioAccount("user", "Khách hàng Demo", "0910000001", RoleType.CUSTOMER, customerPassword);
    }

    private void ensurePortfolioAccount(
            String email,
            String fullName,
            String phoneNumber,
            RoleType roleType,
            String rawPassword
    ) {
        if (!StringUtils.hasText(rawPassword)) {
            log.warn("Skipping portfolio account {} because its demo password is not configured", email);
            return;
        }

        Role role = roleRepository.findByRoleName(roleType)
                .orElseThrow(() -> new IllegalStateException("Missing required role: " + roleType));
        User user = userRepository.findByEmail(email).orElseGet(User::new);
        user.setEmail(email);
        user.setFullName(fullName);
        user.setPhoneNumber(phoneNumber);
        user.setRole(role);
        user.setStatus(UserStatus.ACTIVE);
        if (!passwordEncoder.matches(rawPassword, user.getPasswordHash() == null ? "" : user.getPasswordHash())) {
            user.setPasswordHash(passwordEncoder.encode(rawPassword));
        }
        userRepository.save(user);
    }

    private void seedDatabaseWhenEmpty() throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            if (hasProducts(connection)) {
                log.info("Demo database already contains products; skipping seed import");
                return;
            }

            boolean previousAutoCommit = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.execute("SET FOREIGN_KEY_CHECKS=0");
                ScriptUtils.executeSqlScript(connection, new ClassPathResource("seed/db.sql"));
                statement.execute("SET FOREIGN_KEY_CHECKS=1");
                connection.commit();
                log.info("Imported demo database from classpath:seed/db.sql");
            } catch (Exception exception) {
                connection.rollback();
                throw exception;
            } finally {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("SET FOREIGN_KEY_CHECKS=1");
                }
                connection.setAutoCommit(previousAutoCommit);
            }
        }
    }

    private boolean hasProducts(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT COUNT(*) FROM products")) {
            return resultSet.next() && resultSet.getLong(1) > 0;
        }
    }

    private void rotateSeededPasswords() {
        updatePasswords(ADMIN_ACCOUNTS, adminPassword, "admin");
        updatePasswords(EMPLOYEE_ACCOUNTS, employeePassword, "employee");
        updatePasswords(CUSTOMER_ACCOUNTS, customerPassword, "customer");
    }

    private void updatePasswords(List<String> accounts, String rawPassword, String accountType) {
        if (!StringUtils.hasText(rawPassword)) {
            log.warn("No replacement password configured for {} demo accounts", accountType);
            return;
        }

        int updated = 0;
        for (String email : accounts) {
            User user = userRepository.findByEmail(email).orElse(null);
            if (user != null && !passwordEncoder.matches(rawPassword, user.getPasswordHash())) {
                user.setPasswordHash(passwordEncoder.encode(rawPassword));
                userRepository.save(user);
                updated++;
            }
        }
        log.info("Secured {} {} demo account(s)", updated, accountType);
    }
}
