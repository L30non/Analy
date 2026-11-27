package com.analy.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

/**
 * Holds the web UI's categories, expenses and account, and saves them to a JSON file
 * after every change so data survives restarts.
 */
@Service
public class AnalyStore {

    public static class Category {
        public long id;
        public String name;
    }

    public static class Expense {
        public long id;
        public long categoryId;
        public String name;
        public String description;
        public double amount;
    }

    public static class Account {
        public String username;
        public String passwordHash;
    }

    /** Everything that gets written to disk. */
    public static class Snapshot {
        public Account account;
        public List<Category> categories = new ArrayList<>();
        public List<Expense> expenses = new ArrayList<>();
        public long nextId = 1;
    }

    private final File file;
    private final JsonMapper mapper = JsonMapper.builder().build();
    private Snapshot data;

    public AnalyStore(@Value("${analy.data-file:data/analy.json}") String path) {
        this.file = new File(path);
        load();
    }

    // ---------------- persistence ----------------
    private void load() {
        if (file.exists()) {
            data = mapper.readValue(file, Snapshot.class);
            return;
        }
        // First run: same demo account and data as the console version
        data = new Snapshot();
        data.account = new Account();
        data.account.username = "ChoulongTep";
        data.account.passwordHash = hash("ChoulongTep@12345");
        Category food = newCategory("Food");
        Category transport = newCategory("Transport");
        newExpense(food.id, "Lunch", "Meal with coworker", 12.50);
        newExpense(transport.id, "Bus ticket", "Weekly pass", 8.00);
        save();
    }

    private void save() {
        File dir = file.getAbsoluteFile().getParentFile();
        if (dir != null) dir.mkdirs();
        mapper.writerWithDefaultPrettyPrinter().writeValue(file, data);
    }

    static String hash(String password) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(password.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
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

    public synchronized boolean authenticate(String username, String password) {
        return data.account != null
                && data.account.username.equals(username)
                && data.account.passwordHash.equals(hash(password));
    }

    /** Like the console version, there is a single account; registering replaces it. */
    public synchronized void register(String username, String password) {
        data.account = new Account();
        data.account.username = username;
        data.account.passwordHash = hash(password);
        save();
    }

    // ---------------- reads ----------------
    public synchronized Snapshot view() {
        Snapshot s = new Snapshot();
        s.categories = new ArrayList<>(data.categories);
        s.expenses = new ArrayList<>(data.expenses);
        return s; // account deliberately left out
    }

    // ---------------- categories ----------------
    private Category newCategory(String name) {
        Category c = new Category();
        c.id = data.nextId++;
        c.name = name;
        data.categories.add(c);
        return c;
    }

    private Category findCategory(long id) {
        return data.categories.stream().filter(c -> c.id == id).findFirst()
                .orElseThrow(() -> new ApiException("Category not found."));
    }

    private void checkCategoryName(String name, long exceptId) {
        if (name == null || name.isBlank()) throw new ApiException("Category name cannot be empty.");
        boolean dup = data.categories.stream()
                .anyMatch(c -> c.id != exceptId && c.name.equalsIgnoreCase(name.trim()));
        if (dup) throw new ApiException("A category with this name already exists.");
    }

    public synchronized Category addCategory(String name) {
        checkCategoryName(name, -1);
        Category c = newCategory(name.trim());
        save();
        return c;
    }

    public synchronized void renameCategory(long id, String name) {
        Category c = findCategory(id);
        checkCategoryName(name, id);
        c.name = name.trim();
        save();
    }

    /** Deletes the category together with all of its expenses (same as the console). */
    public synchronized void deleteCategory(long id) {
        findCategory(id);
        data.categories.removeIf(c -> c.id == id);
        data.expenses.removeIf(e -> e.categoryId == id);
        save();
    }

    // ---------------- expenses ----------------
    private Expense newExpense(long categoryId, String name, String desc, double amount) {
        Expense e = new Expense();
        e.id = data.nextId++;
        e.categoryId = categoryId;
        e.name = name;
        e.description = desc;
        e.amount = amount;
        data.expenses.add(e);
        return e;
    }

    private static void checkExpense(String name, Double amount) {
        if (name == null || name.isBlank()) throw new ApiException("Expense name cannot be empty.");
        if (amount == null || amount <= 0 || amount.isNaN() || amount.isInfinite())
            throw new ApiException("Amount must be greater than zero.");
    }

    public synchronized Expense addExpense(long categoryId, String name, String desc, Double amount) {
        findCategory(categoryId);
        checkExpense(name, amount);
        Expense e = newExpense(categoryId, name.trim(), desc == null ? "" : desc.trim(), amount);
        save();
        return e;
    }

    /**
     * Same rules as the console "Update Expense": a blank name, description or amount
     * keeps the current value, and a new amount must be greater than zero.
     */
    public synchronized void updateExpense(long id, String name, String desc, Double amount) {
        Expense e = data.expenses.stream().filter(x -> x.id == id).findFirst()
                .orElseThrow(() -> new ApiException("Expense not found."));
        if (amount != null && (amount <= 0 || amount.isNaN() || amount.isInfinite()))
            throw new ApiException("Amount must be greater than zero.");
        if (name != null && !name.isBlank()) e.name = name.trim();
        if (desc != null && !desc.isBlank()) e.description = desc.trim();
        if (amount != null) e.amount = amount;
        save();
    }

    public synchronized void deleteExpense(long id) {
        if (!data.expenses.removeIf(e -> e.id == id)) throw new ApiException("Expense not found.");
        save();
    }
}
