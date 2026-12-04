package com.analy.model;

import jakarta.persistence.*;

/** A row in the "expenses" table. */
@Entity
@Table(name = "expenses")
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    /** Called "name" in the UI; the column is "title". */
    @Column(name = "title", nullable = false)
    private String title;

    private String description;

    @Column(nullable = false)
    private double amount;

    /** Soft delete: "Delete expense" sets this to true; archived rows stay in the DB but are hidden. */
    @Column(name = "is_archive", nullable = false)
    private boolean archived = false;

    @Column(name = "created_at")
    private String createdAt;

    protected Expense() {
    }

    public Expense(Long userId, Long categoryId, String title, String description, double amount) {
        this.userId = userId;
        this.categoryId = categoryId;
        this.title = title;
        this.description = description;
        this.amount = amount;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = Timestamps.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getCategoryId() { return categoryId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public boolean isArchived() { return archived; }
    public void archive() { this.archived = true; }
    public String getCreatedAt() { return createdAt; }
}
