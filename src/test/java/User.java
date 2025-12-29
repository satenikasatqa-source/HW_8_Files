package com.yourname.model;

import java.util.List;

public class User {
    public int id;
    public String username;
    public String email;
    public List<Order> orders;

    public static class Order {
        public String orderId;
        public String createdAt;
    }
}

