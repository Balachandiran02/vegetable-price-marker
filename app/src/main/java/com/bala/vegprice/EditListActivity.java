package com.bala.vegprice;

import android.app.Activity;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Change the market name and the vegetable list (one vegetable per line). */
public class EditListActivity extends Activity {

    private Store store;
    private EditText market, vegetables;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(R.layout.activity_edit);
        setTitle("Edit vegetable list");
        store = new Store(this);
        market = findViewById(R.id.marketEdit);
        vegetables = findViewById(R.id.vegEdit);

        if (saved == null) {
            market.setText(store.market());
            StringBuilder b = new StringBuilder();
            for (String v : store.vegetables()) {
                if (b.length() > 0) b.append('\n');
                b.append(v);
            }
            vegetables.setText(b.toString());
        }

        findViewById(R.id.save).setOnClickListener(v -> save());
        findViewById(R.id.reset).setOnClickListener(v -> {
            StringBuilder b = new StringBuilder();
            for (String s : Store.DEFAULT_VEGETABLES) {
                if (b.length() > 0) b.append('\n');
                b.append(s);
            }
            vegetables.setText(b.toString());
            market.setText(Store.DEFAULT_MARKET);
        });
    }

    private void save() {
        List<String> list = new ArrayList<>();
        for (String line : vegetables.getText().toString().split("\n")) {
            String v = line.trim();
            if (!v.isEmpty() && !list.contains(v)) list.add(v);
        }
        if (list.isEmpty()) {
            Toast.makeText(this, "Add at least one vegetable", Toast.LENGTH_SHORT).show();
            return;
        }
        store.setVegetables(list);
        store.setMarket(market.getText().toString());
        Toast.makeText(this, "Saved", Toast.LENGTH_SHORT).show();
        finish();
    }
}
