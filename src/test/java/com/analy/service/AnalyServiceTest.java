package com.analy.service;

import com.analy.model.User;
import com.analy.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/** Checks that the business rules from the old console version still hold on top of SQLite. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional // each test is rolled back
class AnalyServiceTest {

    @Autowired AnalyService service;
    @Autowired UserRepository users;
    @Autowired JdbcTemplate jdbc;
    @Autowired EntityManager em;

    long me;

    @BeforeEach
    void setUp() {
        me = service.register("alice", "alice@example.com", "Alice@1").getId();
    }

    private AnalyService.ExpenseView expense(long id) {
        return service.view(me).expenses().stream().filter(e -> e.id() == id).findFirst().orElseThrow();
    }

    // ---------- account ----------

    @Test
    void demoAccountIsSeededOnEmptyDatabase() {
        User demo = service.login("ChoulongTep", "ChoulongTep@12345");
        assertEquals(2, service.view(demo.getId()).categories().size());
    }

    @Test
    void passwordStrengthRules() {
        assertTrue(AnalyService.isPasswordStrong("Ab1!x"));
        assertFalse(AnalyService.isPasswordStrong("Ab1!"));     // too short
        assertFalse(AnalyService.isPasswordStrong("ab1!xy"));   // no capital
        assertFalse(AnalyService.isPasswordStrong("Abc!xy"));   // no number
        assertFalse(AnalyService.isPasswordStrong("Abc1xy"));   // no special char
        assertFalse(AnalyService.isPasswordStrong(null));
    }

    @Test
    void loginChecksUsernameAndPassword() {
        assertEquals(me, service.login(" alice ", "Alice@1").getId());
        assertThrows(ApiException.class, () -> service.login("alice", "wrong"));
        assertThrows(ApiException.class, () -> service.login("", "Alice@1"));
        assertThrows(ApiException.class, () -> service.login("alice", ""));
    }

    @Test
    void passwordIsStoredHashed() {
        String stored = jdbc.queryForObject("select password from users where id = ?", String.class, me);
        assertNotEquals("Alice@1", stored);
        assertTrue(stored.startsWith("$2"));
    }

    @Test
    void registerValidatesInputAndRejectsDuplicates() {
        assertThrows(ApiException.class, () -> service.register("", "b@example.com", "Bob@123"));
        assertThrows(ApiException.class, () -> service.register("bob", "", "Bob@123"));
        assertThrows(ApiException.class, () -> service.register("bob", "not-an-email", "Bob@123"));
        assertThrows(ApiException.class, () -> service.register("bob", "b@example.com", "weak"));
        assertThrows(ApiException.class, () -> service.register("ALICE", "b@example.com", "Bob@123"));
        assertThrows(ApiException.class, () -> service.register("bob", "Alice@Example.com", "Bob@123"));
        assertNotNull(service.register("bob", "b@example.com", "Bob@123").getId());
    }

    // ---------- categories ----------

    @Test
    void categoryNamesMustBeNonEmptyAndUniqueIgnoringCase() {
        service.addCategory(me, "Food");
        assertThrows(ApiException.class, () -> service.addCategory(me, "  "));
        assertThrows(ApiException.class, () -> service.addCategory(me, "food"));
        assertEquals("Fun", service.addCategory(me, "  Fun  ").name());
    }

    @Test
    void renameRejectsAnotherCategorysNameButAllowsOwn() {
        long food = service.addCategory(me, "Food").id();
        service.addCategory(me, "Transport");
        assertThrows(ApiException.class, () -> service.renameCategory(me, food, "TRANSPORT"));
        assertThrows(ApiException.class, () -> service.renameCategory(me, food, ""));
        service.renameCategory(me, food, "FOOD");
        assertEquals("FOOD", service.view(me).categories().get(0).name());
    }

    @Test
    void deletingCategoryDeletesItsExpenses() {
        long food = service.addCategory(me, "Food").id();
        long transport = service.addCategory(me, "Transport").id();
        service.addExpense(me, food, "Dinner", "", 20.0);
        service.addExpense(me, transport, "Bus", "", 1.0);

        service.deleteCategory(me, food);

        var data = service.view(me);
        assertEquals(1, data.categories().size());
        assertEquals(1, data.expenses().size());
        assertEquals("Bus", data.expenses().get(0).name());
    }

    // ---------- per-user data ----------

    @Test
    void usersOnlySeeAndChangeTheirOwnData() {
        long bob = service.register("bob", "bob@example.com", "Bob@123").getId();
        long aliceFood = service.addCategory(me, "Food").id();
        long aliceLunch = service.addExpense(me, aliceFood, "Lunch", "", 5.0).id();

        service.addCategory(bob, "Food"); // same name is fine for a different user
        assertEquals(1, service.view(bob).categories().size());
        assertTrue(service.view(bob).expenses().isEmpty());

        assertThrows(ApiException.class, () -> service.renameCategory(bob, aliceFood, "Mine"));
        assertThrows(ApiException.class, () -> service.deleteCategory(bob, aliceFood));
        assertThrows(ApiException.class, () -> service.addExpense(bob, aliceFood, "X", "", 1.0));
        assertThrows(ApiException.class, () -> service.updateExpense(bob, aliceLunch, "X", "", 1.0));
        assertThrows(ApiException.class, () -> service.deleteExpense(bob, aliceLunch));
    }

    // ---------- expenses ----------

    @Test
    void expenseNeedsNameAndPositiveAmount() {
        long food = service.addCategory(me, "Food").id();
        assertThrows(ApiException.class, () -> service.addExpense(me, food, "", "", 5.0));
        assertThrows(ApiException.class, () -> service.addExpense(me, food, "X", "", 0.0));
        assertThrows(ApiException.class, () -> service.addExpense(me, food, "X", "", -1.0));
        assertThrows(ApiException.class, () -> service.addExpense(me, food, "X", "", null));
        assertEquals("", service.addExpense(me, food, "X", null, 1.0).description()); // description optional
    }

    @Test
    void updateExpenseKeepsBlankFieldsLikeTheConsole() {
        long food = service.addCategory(me, "Food").id();
        long id = service.addExpense(me, food, "Dinner", "With family", 20.0).id();

        service.updateExpense(me, id, "", "", null);
        assertEquals(new AnalyService.ExpenseView(id, food, "Dinner", "With family", 20.0), expense(id));

        assertThrows(ApiException.class, () -> service.updateExpense(me, id, "Dinner", "", 0.0));
        service.updateExpense(me, id, "Brunch", "Alone", 7.5);
        assertEquals(new AnalyService.ExpenseView(id, food, "Brunch", "Alone", 7.5), expense(id));
    }

    @Test
    void deleteExpenseArchivesTheRowInsteadOfRemovingIt() {
        long food = service.addCategory(me, "Food").id();
        long id = service.addExpense(me, food, "Dinner", "", 20.0).id();
        long keep = service.addExpense(me, food, "Lunch", "", 5.0).id();

        service.deleteExpense(me, id);
        em.flush(); // push the pending UPDATE before checking with plain SQL

        // Row is still in the database, marked as archived
        assertEquals(1, jdbc.queryForObject("select is_archive from expenses where id = ?", Integer.class, id));
        assertEquals(0, jdbc.queryForObject("select is_archive from expenses where id = ?", Integer.class, keep));
        // ...but gone from the app
        assertEquals(java.util.List.of(keep), service.view(me).expenses().stream().map(AnalyService.ExpenseView::id).toList());
        assertThrows(ApiException.class, () -> service.updateExpense(me, id, "X", "", 1.0));
        assertThrows(ApiException.class, () -> service.deleteExpense(me, id));
    }

    @Test
    void deletingCategoryAlsoRemovesItsArchivedExpenses() {
        long food = service.addCategory(me, "Food").id();
        long id = service.addExpense(me, food, "Dinner", "", 20.0).id();
        service.deleteExpense(me, id);   // archived
        service.deleteCategory(me, food); // must not be blocked by the archived row's foreign key
        em.flush();
        assertEquals(0, jdbc.queryForObject("select count(*) from expenses where category_id = ?", Integer.class, food));
    }

    @Test
    void archivedExpensesAreHidden() {
        long food = service.addCategory(me, "Food").id();
        long id = service.addExpense(me, food, "Old", "", 3.0).id();
        jdbc.update("update expenses set is_archive = 1 where id = ?", id);
        assertTrue(service.view(me).expenses().isEmpty());
    }
}
