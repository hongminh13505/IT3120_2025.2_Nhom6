package com.bookstore;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

public class DbWiper {
    public static void main(String[] args) {
        try {
            Connection conn = DriverManager.getConnection("jdbc:postgresql://localhost:5432/fahasa_db", "postgres", "ancutkhong1235");
            Statement stmt = conn.createStatement();
            
            System.out.println("Starting wipe...");
            String[] tablesToTruncate = {
                "reviews", "flash_sale_items", "flash_sales", 
                "order_details", "orders", "book_authors", "book_categories",
                "books", "categories", "authors", "publishers", "coupons",
                "cart_items", "carts"
            };
            
            for (String t : tablesToTruncate) {
                try {
                    stmt.execute("TRUNCATE TABLE " + t + " CASCADE");
                    System.out.println("Truncated " + t);
                } catch(Exception ex) {
                    System.out.println("Could not truncate " + t + " (might not exist or other error)");
                }
            }
            
            try {
                int deleted = stmt.executeUpdate("DELETE FROM users WHERE email NOT IN ('admin@bookspace.vn', 'customer@bookspace.vn')");
                System.out.println("Cleaned users table. Deleted " + deleted + " users.");
            } catch(Exception ex) {
                System.out.println("Could not clean users table");
            }
            
            System.out.println("Data wiped successfully.");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
