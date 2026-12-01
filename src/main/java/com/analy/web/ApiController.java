package com.analy.web;

import com.analy.model.User;
import com.analy.service.AnalyService;
import com.analy.service.ApiException;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** JSON API used by the browser page in src/main/resources/static/index.html. */
@RestController
@RequestMapping("/api")
public class ApiController {

    record Credentials(String username, String email, String password) {}
    record NameBody(String name) {}
    record ExpenseBody(String name, String description, Double amount) {}

    private static final String SESSION_USER_ID = "userId";
    private static final String SESSION_USERNAME = "username";

    private final AnalyService service;

    public ApiController(AnalyService service) {
        this.service = service;
    }

    /** The logged-in user's id; answers 401 if nobody is logged in. */
    private static long userId(HttpSession session) {
        Object id = session.getAttribute(SESSION_USER_ID);
        if (id == null) throw new NotLoggedIn();
        return (Long) id;
    }

    static class NotLoggedIn extends RuntimeException {}

    private static Map<String, Object> startSession(User user, HttpSession session) {
        session.setAttribute(SESSION_USER_ID, user.getId());
        session.setAttribute(SESSION_USERNAME, user.getUsername());
        return Map.of("loggedIn", true, "username", user.getUsername());
    }

    // ---------------- account ----------------
    @GetMapping("/me")
    public Map<String, Object> me(HttpSession session) {
        Object u = session.getAttribute(SESSION_USERNAME);
        return u == null ? Map.of("loggedIn", false) : Map.of("loggedIn", true, "username", u);
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Credentials c, HttpSession session) {
        return startSession(service.login(c.username(), c.password()), session);
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Credentials c, HttpSession session) {
        return startSession(service.register(c.username(), c.email(), c.password()), session);
    }

    @PostMapping("/logout")
    public Map<String, Object> logout(HttpSession session) {
        session.invalidate();
        return Map.of("loggedIn", false);
    }

    // ---------------- data ----------------
    @GetMapping("/data")
    public AnalyService.DataView data(HttpSession session) {
        return service.view(userId(session));
    }

    @PostMapping("/categories")
    public AnalyService.CategoryView addCategory(@RequestBody NameBody b, HttpSession session) {
        return service.addCategory(userId(session), b.name());
    }

    @PutMapping("/categories/{id}")
    public void renameCategory(@PathVariable long id, @RequestBody NameBody b, HttpSession session) {
        service.renameCategory(userId(session), id, b.name());
    }

    @DeleteMapping("/categories/{id}")
    public void deleteCategory(@PathVariable long id, HttpSession session) {
        service.deleteCategory(userId(session), id);
    }

    @PostMapping("/categories/{id}/expenses")
    public AnalyService.ExpenseView addExpense(@PathVariable long id, @RequestBody ExpenseBody b, HttpSession session) {
        return service.addExpense(userId(session), id, b.name(), b.description(), b.amount());
    }

    @PutMapping("/expenses/{id}")
    public void updateExpense(@PathVariable long id, @RequestBody ExpenseBody b, HttpSession session) {
        service.updateExpense(userId(session), id, b.name(), b.description(), b.amount());
    }

    @DeleteMapping("/expenses/{id}")
    public void deleteExpense(@PathVariable long id, HttpSession session) {
        service.deleteExpense(userId(session), id);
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
