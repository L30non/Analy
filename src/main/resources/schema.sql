-- Analy database schema (SQLite).
-- Based on the team's analy.db; the only change is categories.user_id so each user has their own categories.
-- Runs on every startup; IF NOT EXISTS keeps existing data untouched.

CREATE TABLE IF NOT EXISTS "users" (
	"id"	INTEGER NOT NULL UNIQUE,
	"username"	TEXT NOT NULL,
	"email"	TEXT NOT NULL UNIQUE,
	"password"	TEXT NOT NULL,
	"created_at"	TEXT NOT NULL,
	PRIMARY KEY("id" AUTOINCREMENT)
);

CREATE TABLE IF NOT EXISTS "categories" (
	"id"	INTEGER NOT NULL UNIQUE,
	"user_id"	INTEGER NOT NULL,
	"name"	TEXT NOT NULL,
	"created_at"	TEXT NOT NULL,
	PRIMARY KEY("id" AUTOINCREMENT),
	CONSTRAINT "User Id" FOREIGN KEY("user_id") REFERENCES "users"("id")
);

CREATE TABLE IF NOT EXISTS "expenses" (
	"id"	INTEGER NOT NULL UNIQUE,
	"user_id"	INTEGER NOT NULL,
	"category_id"	INTEGER NOT NULL,
	"title"	TEXT NOT NULL,
	"description"	TEXT,
	"amount"	NUMERIC NOT NULL,
	"is_archive"	INTEGER NOT NULL DEFAULT 0,
	"created_at"	TEXT,
	PRIMARY KEY("id" AUTOINCREMENT),
	CONSTRAINT "Category Id" FOREIGN KEY("category_id") REFERENCES "categories"("id"),
	CONSTRAINT "User Id" FOREIGN KEY("user_id") REFERENCES "users"("id")
);
