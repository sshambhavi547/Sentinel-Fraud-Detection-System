package com.frauddetect.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Stable behavioural profiles for the simulated customers: each user has a
 * typical spend level, a home city and two known devices. Profiles are derived
 * deterministically from the user id, so they survive restarts. This is what
 * gives the fraud engine a real baseline to compare each transaction against.
 */
@Component
public class UserProfileRegistry {

    public record Profile(String userId, double typicalAmount, String homeCity, List<String> devices) {}

    public static final List<String> DOMESTIC_CITIES = List.of(
            "Lucknow, IN", "Delhi, IN", "Mumbai, IN", "Bengaluru, IN",
            "Chennai, IN", "Kolkata, IN", "Jaipur, IN");

    public static final List<String> FOREIGN_CITIES = List.of("Lagos, NG", "Kyiv, UA", "Hanoi, VN");

    public static final List<String> MERCHANTS = List.of(
            "Amazon India", "Flipkart", "Swiggy", "Zomato", "BigBasket",
            "Reliance Digital", "IRCTC", "BookMyShow", "Uber", "PhonePe Recharge");

    public static final List<String> CATEGORIES = List.of(
            "e-commerce", "food-delivery", "travel", "utilities", "entertainment", "electronics");

    private final List<Profile> profiles;

    public UserProfileRegistry(@Value("${fraud-detection.simulator.user-count}") int userCount) {
        List<Profile> list = new ArrayList<>();
        for (int i = 0; i < userCount; i++) {
            String userId = "USR-" + (1001 + i);
            Random r = new Random(userId.hashCode());
            double typical = Math.round(500 + r.nextDouble() * 3500);
            String home = DOMESTIC_CITIES.get(r.nextInt(DOMESTIC_CITIES.size()));
            String suffix = userId.substring(4);
            list.add(new Profile(userId, typical, home, List.of("DEV-" + suffix + "-A", "DEV-" + suffix + "-B")));
        }
        this.profiles = List.copyOf(list);
    }

    public List<Profile> all() {
        return profiles;
    }

    public Profile random(Random random) {
        return profiles.get(random.nextInt(profiles.size()));
    }
}
