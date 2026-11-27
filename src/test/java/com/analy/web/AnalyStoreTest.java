package com.analy.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** Checks that the business rules from the old console version still hold. */
class AnalyStoreTest {

    @TempDir
    Path dir;
    AnalyStore store;

    @BeforeEach
    void setUp() {
        store = new AnalyStore(dir.resolve("analy.json").toString());
    }

    private AnalyStore.Category cat(String name) {
        return store.view().categories.stream().filter(c -> c.name.equals(name)).findFirst().orElseThrow();
    }

    @Test
    void seedsDemoAccountAndCategories() {
        assertTrue(store.authenticate("ChoulongTep", "ChoulongTep@12345"));
        assertFalse(store.authenticate("ChoulongTep", "wrong"));
        assertEquals(2, store.view().categories.size());
    }

    @Test
    void passwordStrengthRules() {
        assertTrue(AnalyStore.isPasswordStrong("Ab1!x"));
        assertFalse(AnalyStore.isPasswordStrong("Ab1!"));     // too short
        assertFalse(AnalyStore.isPasswordStrong("ab1!xy"));   // no capital
        assertFalse(AnalyStore.isPasswordStrong("Abc!xy"));   // no number
        assertFalse(AnalyStore.isPasswordStrong("Abc1xy"));   // no special char
        assertFalse(AnalyStore.isPasswordStrong(null));
    }

    @Test
    void registerReplacesTheSingleAccount() {
        store.register("bob", "Bob@123");
        assertTrue(store.authenticate("bob", "Bob@123"));
        assertFalse(store.authenticate("ChoulongTep", "ChoulongTep@12345"));
    }

    @Test
    void categoryNamesMustBeNonEmptyAndUniqueIgnoringCase() {
        assertThrows(ApiException.class, () -> store.addCategory("  "));
        assertThrows(ApiException.class, () -> store.addCategory("food"));
        assertEquals("Fun", store.addCategory("  Fun  ").name);
    }

    @Test
    void renameRejectsOtherCategoriesNameButAllowsOwn() {
        long food = cat("Food").id;
        assertThrows(ApiException.class, () -> store.renameCategory(food, "TRANSPORT"));
        assertThrows(ApiException.class, () -> store.renameCategory(food, ""));
        store.renameCategory(food, "FOOD");
        assertEquals("FOOD", cat("FOOD").name);
    }

    @Test
    void deletingCategoryDeletesItsExpenses() {
        long food = cat("Food").id;
        store.addExpense(food, "Dinner", "", 20.0);
        store.deleteCategory(food);
        assertTrue(store.view().expenses.stream().noneMatch(e -> e.categoryId == food));
        assertEquals(1, store.view().categories.size());
    }

    @Test
    void expenseNeedsNameAndPositiveAmount() {
        long food = cat("Food").id;
        assertThrows(ApiException.class, () -> store.addExpense(food, "", "", 5.0));
        assertThrows(ApiException.class, () -> store.addExpense(food, "X", "", 0.0));
        assertThrows(ApiException.class, () -> store.addExpense(food, "X", "", -1.0));
        assertThrows(ApiException.class, () -> store.addExpense(food, "X", "", null));
        assertEquals("", store.addExpense(food, "X", null, 1.0).description); // description optional
    }

    @Test
    void updateExpenseKeepsBlankFieldsLikeTheConsole() {
        long food = cat("Food").id;
        long id = store.addExpense(food, "Dinner", "With family", 20.0).id;

        store.updateExpense(id, "", "", null);
        AnalyStore.Expense e = store.view().expenses.stream().filter(x -> x.id == id).findFirst().orElseThrow();
        assertEquals("Dinner", e.name);
        assertEquals("With family", e.description);
        assertEquals(20.0, e.amount);

        assertThrows(ApiException.class, () -> store.updateExpense(id, "Dinner", "", 0.0));
        store.updateExpense(id, "Brunch", "Alone", 7.5);
        e = store.view().expenses.stream().filter(x -> x.id == id).findFirst().orElseThrow();
        assertEquals("Brunch", e.name);
        assertEquals("Alone", e.description);
        assertEquals(7.5, e.amount);
    }

    @Test
    void dataSurvivesRestart() {
        store.addCategory("Fun");
        AnalyStore reopened = new AnalyStore(dir.resolve("analy.json").toString());
        assertTrue(reopened.view().categories.stream().anyMatch(c -> c.name.equals("Fun")));
    }
}
