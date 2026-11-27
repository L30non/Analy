package com.analy.web;

import com.analy.User;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** JSON API used by the browser page in src/main/resources/static/index.html. */
@RestController
@RequestMapping("/api")
@Profile("web")
public class ApiController {

    record Credentials(String username, String password) {}
    record NameBody(String name) {}
    record ExpenseBody(String name, String description, Double amount) {}

    private static final String SESSION_USER = "user";

    private final AnalyStore store;

    public ApiController(AnalyStore store) {
        this.store = store;
    }

    private static void requireLogin(HttpSession session) {
        if (session.getAttribute(SESSION_USER) == null) throw new NotLoggedIn();
    }

    static class NotLoggedIn extends RuntimeException {}

    // ---------------- account ----------------
    @GetMapping("/me")
    public Map<String, Object> me(HttpSession session) {
        Object u = session.getAttribute(SESSION_USER);
        return u == null ? Map.of("loggedIn", false) : Map.of("loggedIn", true, "username", u);
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Credentials c, HttpSession session) {
        String u = c.username() == null ? "" : c.username().trim();
        String p = c.password() == null ? "" : c.password().trim();
        if (u.isEmpty() || p.isEmpty()) throw new ApiException("Username and password cannot be empty.");
        if (!store.authenticate(u, p)) throw new ApiException("Invalid credential. Please enter again.");
        session.setAttribute(SESSION_USER, u);
        return me(session);
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Credentials c, HttpSession session) {
        String u = c.username() == null ? "" : c.username().trim();
        String p = c.password() == null ? "" : c.password().trim();
        if (u.isEmpty()) throw new ApiException("Username cannot be empty.");
        // Same rule as the console version
        if (!User.isPasswordStrong(p)) {
            throw new ApiException("Password needs at least 5 characters, one number, one capital letter and one special character.");
        }
        store.register(u, p);
        session.setAttribute(SESSION_USER, u);
        return me(session);
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(HttpSession session) {
        session.invalidate();
        return Map.of("loggedIn", false);
    }

    // ---------------- data ----------------
    @GetMapping("/data")
    public AnalyStore.Snapshot data(HttpSession session) {
        requireLogin(session);
        return store.view();
    }

    @PostMapping("/categories")
    public AnalyStore.Category addCategory(@RequestBody NameBody b, HttpSession session) {
        requireLogin(session);
        return store.addCategory(b.name());
    }

    @PutMapping("/categories/{id}")
    public void renameCategory(@PathVariable long id, @RequestBody NameBody b, HttpSession session) {
        requireLogin(session);
        store.renameCategory(id, b.name());
    }

    @DeleteMapping("/categories/{id}")
    public void deleteCategory(@PathVariable long id, HttpSession session) {
        requireLogin(session);
        store.deleteCategory(id);
    }

    @PostMapping("/categories/{id}/expenses")
    public AnalyStore.Expense addExpense(@PathVariable long id, @RequestBody ExpenseBody b, HttpSession session) {
        requireLogin(session);
        return store.addExpense(id, b.name(), b.description(), b.amount());
    }

    @PutMapping("/expenses/{id}")
    public void updateExpense(@PathVariable long id, @RequestBody ExpenseBody b, HttpSession session) {
        requireLogin(session);
        store.updateExpense(id, b.name(), b.description(), b.amount());
    }

    @DeleteMapping("/expenses/{id}")
    public void deleteExpense(@PathVariable long id, HttpSession session) {
        requireLogin(session);
        store.deleteExpense(id);
    }

    // ---------------- errors ----------------
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, String>> onApiError(ApiException e) {
        return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
    }

    @ExceptionHandler(NotLoggedIn.class)
    public ResponseEntity<Map<String, String>> onNotLoggedIn() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Please log in."));
    }
}
