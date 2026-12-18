package com.bala.vegprice;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/**
 * One screen: vegetable names on the left, price boxes on the right.
 * Yesterday's prices stay filled in; change only what changed.
 * "Download & Send Excel" makes "DD.MM.YYYY Arani US Daily price report.xlsx",
 * saves it in Downloads and opens the share screen (WhatsApp).
 * "Send as Text" shares the same list as a message.
 */
public class MainActivity extends Activity {

    private static final String XLSX_MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final int MENU_EDIT = 1, MENU_CLEAR = 2;

    private Store store;
    private final Calendar date = Calendar.getInstance();
    private final List<String> vegetables = new ArrayList<>();
    private final List<EditText> boxes = new ArrayList<>();
    private LinearLayout list;
    private TextView dateView, marketView;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        setContentView(R.layout.activity_main);
        store = new Store(this);
        list = findViewById(R.id.list);
        dateView = findViewById(R.id.date);
        marketView = findViewById(R.id.market);

        if (saved != null && saved.containsKey("date")) date.setTimeInMillis(saved.getLong("date"));

        findViewById(R.id.dateBox).setOnClickListener(v -> pickDate());
        findViewById(R.id.sendExcel).setOnClickListener(v -> sendExcel());
        findViewById(R.id.sendText).setOnClickListener(v -> sendText());
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong("date", date.getTimeInMillis());
    }

    @Override
    protected void onResume() {
        super.onResume();
        buildList();        // also picks up changes made in "Edit vegetable list"
        showDate();
        marketView.setText(store.market());
    }

    // ------------------------------------------------------------ menu

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, MENU_EDIT, 0, "Edit vegetable list");
        menu.add(0, MENU_CLEAR, 1, "Clear all prices");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == MENU_EDIT) {
            startActivity(new Intent(this, EditListActivity.class));
            return true;
        }
        if (item.getItemId() == MENU_CLEAR) {
            new AlertDialog.Builder(this)
                    .setMessage("Clear all prices?")
                    .setPositiveButton("Clear", (d, w) -> {
                        for (int i = 0; i < boxes.size(); i++) boxes.get(i).setText("");
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ------------------------------------------------------------ list

    private int dp(float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private void buildList() {
        vegetables.clear();
        vegetables.addAll(store.vegetables());
        boxes.clear();
        list.removeAllViews();

        for (int i = 0; i < vegetables.size(); i++) {
            final String veg = vegetables.get(i);
            final boolean last = i == vegetables.size() - 1;

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackgroundColor(i % 2 == 0 ? Color.WHITE : 0xFFF7F9F7);
            row.setPadding(dp(16), dp(6), dp(12), dp(6));
            row.setMinimumHeight(dp(56));

            TextView name = new TextView(this);
            name.setText((i + 1) + ".  " + veg);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
            name.setTextColor(0xFF1E2A22);
            row.addView(name, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            final EditText box = new EditText(this);
            box.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
            box.setSingleLine(true);
            box.setSelectAllOnFocus(true);       // typing replaces the old price
            box.setGravity(Gravity.CENTER);
            box.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
            box.setTextColor(0xFF1E2A22);
            box.setHint("-");
            box.setImeOptions(last ? EditorInfo.IME_ACTION_DONE : EditorInfo.IME_ACTION_NEXT);
            box.setText(store.price(veg));
            box.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
                @Override public void afterTextChanged(Editable s) { store.setPrice(veg, s.toString()); }
            });
            if (last) {
                box.setOnEditorActionListener((v, id, e) -> {
                    if (id == EditorInfo.IME_ACTION_DONE) { hideKeyboard(); v.clearFocus(); return true; }
                    return false;
                });
            }
            row.addView(box, new LinearLayout.LayoutParams(dp(120), LinearLayout.LayoutParams.WRAP_CONTENT));
            row.setOnClickListener(v -> { box.requestFocus(); showKeyboard(box); });

            boxes.add(box);
            list.addView(row, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
    }

    private void showKeyboard(View v) {
        InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (im != null) im.showSoftInput(v, InputMethodManager.SHOW_IMPLICIT);
    }

    private void hideKeyboard() {
        View v = getCurrentFocus();
        InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (im != null && v != null) im.hideSoftInputFromWindow(v.getWindowToken(), 0);
    }

    // ------------------------------------------------------------ date

    private String dateText() {
        return new SimpleDateFormat("dd.MM.yyyy", Locale.ENGLISH).format(date.getTime());
    }

    private void showDate() {
        Calendar today = Calendar.getInstance();
        boolean isToday = today.get(Calendar.YEAR) == date.get(Calendar.YEAR)
                && today.get(Calendar.DAY_OF_YEAR) == date.get(Calendar.DAY_OF_YEAR);
        dateView.setText(dateText() + (isToday ? "  (Today)" : ""));
    }

    private void pickDate() {
        new DatePickerDialog(this, (view, y, m, d) -> {
            date.set(y, m, d);
            showDate();
        }, date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH)).show();
    }

    // ------------------------------------------------------------ send

    private String reportName() {
        return dateText() + " " + store.market() + " Daily price report";
    }

    private List<String[]> rows() {
        List<String[]> rows = new ArrayList<>();
        for (int i = 0; i < vegetables.size(); i++) {
            rows.add(new String[]{vegetables.get(i), boxes.get(i).getText().toString().trim()});
        }
        return rows;
    }

    private boolean anyPrice(List<String[]> rows) {
        for (String[] r : rows) if (XlsxWriter.cleanNumber(r[1]) != null) return true;
        return false;
    }

    private void sendExcel() {
        hideKeyboard();
        List<String[]> rows = rows();
        if (!anyPrice(rows)) {
            Toast.makeText(this, "Enter the prices first", Toast.LENGTH_SHORT).show();
            return;
        }
        String name = reportName();
        try {
            File dir = new File(getCacheDir(), "reports");
            if (!dir.exists()) dir.mkdirs();
            File[] old = dir.listFiles();
            if (old != null) for (File f : old) f.delete();

            File file = new File(dir, name + ".xlsx");
            XlsxWriter.write(file, name + ".", rows);

            boolean saved = saveToDownloads(file);

            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", file);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType(XLSX_MIME);
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.setClipData(ClipData.newRawUri(name, uri));
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, "Send Excel"));

            if (saved) Toast.makeText(this, "Saved in Downloads", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "Could not make Excel: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    /** Keeps a copy in the phone's Downloads folder (Android 10 and above). */
    private boolean saveToDownloads(File file) {
        if (Build.VERSION.SDK_INT < 29) return false;
        try {
            ContentResolver cr = getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.MediaColumns.DISPLAY_NAME, file.getName());
            v.put(MediaStore.MediaColumns.MIME_TYPE, XLSX_MIME);
            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Vegetable Price");
            Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            if (uri == null) return false;
            try (OutputStream os = cr.openOutputStream(uri); InputStream is = new FileInputStream(file)) {
                if (os == null) return false;
                byte[] buf = new byte[16 * 1024];
                int n;
                while ((n = is.read(buf)) > 0) os.write(buf, 0, n);
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void sendText() {
        hideKeyboard();
        List<String[]> rows = rows();
        if (!anyPrice(rows)) {
            Toast.makeText(this, "Enter the prices first", Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder b = new StringBuilder();
        b.append(reportName()).append("\n\n");
        for (int i = 0; i < rows.size(); i++) {
            String price = XlsxWriter.cleanNumber(rows.get(i)[1]);
            b.append(i + 1).append(". ").append(rows.get(i)[0]).append(" - ")
             .append(price == null ? "-" : "Rs." + price).append('\n');
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_TEXT, b.toString().trim());
        startActivity(Intent.createChooser(send, "Send prices"));
    }
}
