package com.analy.service;

import com.analy.model.Category;
import com.analy.model.Expense;
import com.analy.model.User;
import com.analy.repository.CategoryRepository;
import com.analy.repository.ExpenseRepository;
import com.analy.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business rules for Analy, carried over from the console version, now stored in SQLite.
 * Every category/expense operation is scoped to the logged-in user's id.
 */
@Service
@Transactional
public class AnalyService {

    // What the web page receives. Field names match what index.html expects.
    public record CategoryView(long id, String name) {}
    public record ExpenseView(long id, long categoryId, String name, String description, double amount) {}
    public record DataView(List<CategoryView> categories, List<ExpenseView> expenses) {}

    private static final String EMAIL_PATTERN = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    private final UserRepository users;
    private final CategoryRepository categories;
    private final ExpenseRepository expenses;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AnalyService(UserRepository users, CategoryRepository categories, ExpenseRepository expenses) {
        this.users = users;
        this.categories = categories;
        this.expenses = expenses;
    }

    // ---------------- account ----------------

    /**
     * Same rule as the console Register page. A strong password has:
     * at least one special character, at least five characters,
     * at least one number and at least one capital letter.
     */
    public static boolean isPasswordStrong(String password) {
        if (password == null) return false;
        boolean isContainSpecialChar = password.matches(".*[^a-zA-Z0-9\\s].*");
        boolean isContainOneNum = password.matches(".*[0-9].*");
        boolean isContainCapitalChar = password.matches(".*[A-Z].*");
        boolean isFiveCharLong = password.length() >= 5;
        return isContainSpecialChar && isContainOneNum && isContainCapitalChar && isFiveCharLong;
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    @Transactional(readOnly = true)
    public User login(String username, String password) {
        String u = clean(username);
        String p = clean(password);
        if (u.isEmpty()) throw new ApiException("Username cannot be empty.");
        if (p.isEmpty()) throw new ApiException("Password cannot be empty.");
        return users.findByUsername(u)
                .filter(user -> passwordEncoder.matches(p, user.getPasswordHash()))
                .orElseThrow(() -> new ApiException("Invalid credential. Please enter again."));
    }

    public User register(String username, String email, String password) {
        String u = clean(username);
        String e = clean(email).toLowerCase();
        String p = clean(password);
        if (u.isEmpty()) throw new ApiException("Username cannot be empty.");
        if (e.isEmpty()) throw new ApiException("Email cannot be empty.");
        if (!e.matches(EMAIL_PATTERN)) throw new ApiException("Please enter a valid email address.");
        if (p.isEmpty()) throw new ApiException("Please enter your password.");
        if (!isPasswordStrong(p)) {
            throw new ApiException("Password needs at least 5 characters, one number, one capital letter and one special character.");
        }
        if (users.existsByUsernameIgnoreCase(u)) throw new ApiException("This username is already taken.");
        if (users.existsByEmailIgnoreCase(e)) throw new ApiException("An account with this email already exists.");
        return users.save(new User(u, e, passwordEncoder.encode(p)));
    }

    // ---------------- reads ----------------

    @Transactional(readOnly = true)
    public DataView view(long userId) {
        List<CategoryView> cats = categories.findByUserIdOrderById(userId).stream()
                .map(c -> new CategoryView(c.getId(), c.getName()))
                .toList();
        List<ExpenseView> exps = expenses.findByUserIdAndArchivedFalseOrderById(userId).stream()
                .map(AnalyService::toView)
                .toList();
        return new DataView(cats, exps);
    }

    private static ExpenseView toView(Expense e) {
        return new ExpenseView(e.getId(), e.getCategoryId(), e.getTitle(),
                e.getDescription() == null ? "" : e.getDescription(), e.getAmount());
    }

    // ---------------- categories ----------------

    private Category findCategory(long userId, long id) {
        return categories.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ApiException("Category not found."));
    }

    public CategoryView addCategory(long userId, String name) {
        String n = clean(name);
        if (n.isEmpty()) throw new ApiException("Category name cannot be empty.");
        if (categories.existsByUserIdAndNameIgnoreCase(userId, n)) {
            throw new ApiException("A category with this name already exists.");
        }
        Category c = categories.save(new Category(userId, n));
        return new CategoryView(c.getId(), c.getName());
    }

    public void renameCategory(long userId, long id, String name) {
        Category c = findCategory(userId, id);
        String n = clean(name);
        if (n.isEmpty()) throw new ApiException("Category name cannot be empty.");
        if (categories.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, n, id)) {
            throw new ApiException("A category with this name already exists.");
        }
        c.setName(n);
    }

    /** Deletes the category together with all of its expenses (same as the console). */
    public void deleteCategory(long userId, long id) {
        Category c = findCategory(userId, id);
        expenses.deleteByCategoryId(c.getId());
        categories.delete(c);
    }

    // ---------------- expenses ----------------

    private static void checkAmount(Double amount) {
        if (amount == null || amount <= 0 || amount.isNaN() || amount.isInfinite()) {
            throw new ApiException("Amount must be greater than zero.");
        }
    }

    public ExpenseView addExpense(long userId, long categoryId, String name, String description, Double amount) {
        Category c = findCategory(userId, categoryId);
        String n = clean(name);
        if (n.isEmpty()) throw new ApiException("Expense name cannot be empty.");
        checkAmount(amount);
        Expense e = expenses.save(new Expense(userId, c.getId(), n, clean(description), amount));
        return toView(e);
    }

    /**
     * Same rules as the console "Update Expense": a blank name, description or amount
     * keeps the current value, and a new amount must be greater than zero.
     */
    public void updateExpense(long userId, long id, String name, String description, Double amount) {
        Expense e = expenses.findByIdAndUserIdAndArchivedFalse(id, userId)
                .orElseThrow(() -> new ApiException("Expense not found."));
        if (amount != null) checkAmount(amount);
        if (!clean(name).isEmpty()) e.setTitle(clean(name));
        if (!clean(description).isEmpty()) e.setDescription(clean(description));
        if (amount != null) e.setAmount(amount);
    }

    /**
     * Soft delete: sets is_archive = 1 instead of removing the row, so the expense
     * disappears from the app but stays in the database.
     */
    public void deleteExpense(long userId, long id) {
        Expense e = expenses.findByIdAndUserIdAndArchivedFalse(id, userId)
                .orElseThrow(() -> new ApiException("Expense not found."));
        e.archive();
    }
}
