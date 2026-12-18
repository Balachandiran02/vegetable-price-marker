package com.bala.vegprice;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/** Saved settings: market name, vegetable list, last entered prices. */
final class Store {

    static final String DEFAULT_MARKET = "Arani US";

    // Same order as the office's daily price report
    static final String[] DEFAULT_VEGETABLES = {
            "Brinjal", "Tomato", "Ladies Finger", "BroadBeans", "Cluster Beans", "Drum stick",
            "Radish", "Snake Gourd", "Bitter gourd", "Ridged Gourd", "Bottle Gourd", "Pumpkin",
            "Ashgourd", "Plantain", "Colacassia", "Yam", "Coccinia", "Chillies", "Onion Small",
            "Onion Big", "Beans", "Carrot", "Beet Root", "Potato", "Cabbage", "Cauliflower",
            "Knol khol", "Chowchow", "Greens", "Curry Leaves", "Coriander Leaves", "Mint",
            "Ginger", "Garlic", "Lemon", "Banana", "Papaya", "Guava", "Tender Coconut", "Coconut"
    };

    private final SharedPreferences p;

    Store(Context c) {
        p = c.getSharedPreferences("vegprice", Context.MODE_PRIVATE);
    }

    String market() {
        String m = p.getString("market", DEFAULT_MARKET);
        return m == null || m.trim().isEmpty() ? DEFAULT_MARKET : m.trim();
    }

    void setMarket(String m) {
        p.edit().putString("market", m == null ? "" : m.trim()).apply();
    }

    List<String> vegetables() {
        String saved = p.getString("vegetables", null);
        List<String> out = new ArrayList<>();
        if (saved == null) {
            for (String v : DEFAULT_VEGETABLES) out.add(v);
            return out;
        }
        for (String line : saved.split("\n")) {
            String v = line.trim();
            if (!v.isEmpty()) out.add(v);
        }
        return out;
    }

    void setVegetables(List<String> list) {
        StringBuilder b = new StringBuilder();
        for (String v : list) {
            String t = v.trim();
            if (t.isEmpty()) continue;
            if (b.length() > 0) b.append('\n');
            b.append(t);
        }
        p.edit().putString("vegetables", b.toString()).apply();
    }

    String price(String vegetable) {
        return p.getString("price_" + vegetable, "");
    }

    void setPrice(String vegetable, String price) {
        p.edit().putString("price_" + vegetable, price == null ? "" : price.trim()).apply();
    }
}
