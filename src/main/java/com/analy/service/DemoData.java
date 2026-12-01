package com.analy.service;

import com.analy.model.User;
import com.analy.repository.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * On an empty database, creates the same demo account and data the console version had,
 * so the app can be tried right away.
 */
@Component
public class DemoData implements ApplicationRunner {

    private final UserRepository users;
    private final AnalyService service;

    public DemoData(UserRepository users, AnalyService service) {
        this.users = users;
        this.service = service;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (users.count() > 0) return;
        User demo = service.register("ChoulongTep", "demo@analy.local", "ChoulongTep@12345");
        long food = service.addCategory(demo.getId(), "Food").id();
        service.addCategory(demo.getId(), "Transport");
        service.addExpense(demo.getId(), food, "Lunch", "Meal with coworker", 12.50);
    }
}
