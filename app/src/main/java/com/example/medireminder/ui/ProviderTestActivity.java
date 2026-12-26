package com.example.medireminder.ui;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

/** Simple in-app utility screen to exercise ContentProvider CRUD. Not exported. */
public class ProviderTestActivity extends AppCompatActivity {
    private static final Uri BASE = Uri.parse("content://com.example.medireminder.provider/prescriptions");
    private TextView log;
    private EditText inputId;
    private EditText inputName;

    @Override protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle("Provider Tools");
        if (getSupportActionBar() != null) {
            getSupportActionBar().setSubtitle("ContentProvider tester");
        }

        ScrollView root = new ScrollView(this);
        root.setBackgroundColor(getColorCompat(com.example.medireminder.R.color.md_background));
        android.widget.LinearLayout col = new android.widget.LinearLayout(this);
        col.setOrientation(android.widget.LinearLayout.VERTICAL);
        col.setPadding(dp(16), dp(16), dp(16), dp(16));
        root.addView(col);

        TextView header = new TextView(this);
        header.setText("Provider Test UI");
        header.setTextColor(getColorCompat(com.example.medireminder.R.color.metallic_blue));
        header.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        header.setTypeface(Typeface.DEFAULT_BOLD);
        android.widget.LinearLayout.LayoutParams headerLp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
        );
        headerLp.bottomMargin = dp(12);
        col.addView(header, headerLp);

        android.widget.LinearLayout card = new android.widget.LinearLayout(this);
        card.setOrientation(android.widget.LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        GradientDrawable cardBg = new GradientDrawable();
        cardBg.setColor(getColorCompat(com.example.medireminder.R.color.card_surface));
        cardBg.setCornerRadius(dp(12));
        cardBg.setStroke(dp(1), Color.parseColor("#E5E8F0"));
        card.setBackground(cardBg);
        android.widget.LinearLayout.LayoutParams cardLp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
        );
        cardLp.bottomMargin = dp(16);
        col.addView(card, cardLp);

        inputName = new EditText(this);
        inputName.setHint("shortName");
        styleInput(inputName);
        card.addView(inputName);

        inputId = new EditText(this);
        inputId.setHint("ID (for update/delete)");
        inputId.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        styleInput(inputId);
        android.widget.LinearLayout.LayoutParams idLp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
        );
        idLp.topMargin = dp(8);
        card.addView(inputId, idLp);

        Button btnInsert = new Button(this); btnInsert.setText("Insert"); styleBtn(btnInsert);
        Button btnQuery = new Button(this); btnQuery.setText("Read ID"); styleBtn(btnQuery);
        Button btnUpdate = new Button(this); btnUpdate.setText("Update ID"); styleBtn(btnUpdate);
        Button btnDelete = new Button(this); btnDelete.setText("Delete ID"); styleBtn(btnDelete);

        android.widget.LinearLayout row1 = new android.widget.LinearLayout(this);
        row1.setOrientation(android.widget.LinearLayout.HORIZONTAL);
        android.widget.LinearLayout row2 = new android.widget.LinearLayout(this);
        row2.setOrientation(android.widget.LinearLayout.HORIZONTAL);

        android.widget.LinearLayout.LayoutParams rowLp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
        );
        rowLp.topMargin = dp(12);
        row1.setLayoutParams(rowLp);
        row2.setLayoutParams(rowLp);

        android.widget.LinearLayout.LayoutParams btnLpLeft = new android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnLpLeft.leftMargin = dp(8);
        btnLpLeft.rightMargin = dp(6);
        android.widget.LinearLayout.LayoutParams btnLpRight = new android.widget.LinearLayout.LayoutParams(0, android.widget.LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        btnLpRight.leftMargin = dp(6);
        btnLpRight.rightMargin = dp(8);

        row1.addView(btnInsert, btnLpLeft);
        row1.addView(btnQuery, btnLpRight);
        row2.addView(btnUpdate, btnLpLeft);
        row2.addView(btnDelete, btnLpRight);

        card.addView(row1);
        card.addView(row2);

        // Log area in its own card
        android.widget.LinearLayout logCard = new android.widget.LinearLayout(this);
        logCard.setOrientation(android.widget.LinearLayout.VERTICAL);
        logCard.setPadding(dp(12), dp(12), dp(12), dp(12));
        GradientDrawable logBg = new GradientDrawable();
        logBg.setColor(getColorCompat(com.example.medireminder.R.color.card_surface));
        logBg.setCornerRadius(dp(12));
        logBg.setStroke(dp(1), Color.parseColor("#E5E8F0"));
        logCard.setBackground(logBg);

        TextView logTitle = new TextView(this);
        logTitle.setText("Log");
        logTitle.setTypeface(Typeface.DEFAULT_BOLD);
        logTitle.setTextColor(Color.parseColor("#556070"));
        android.widget.LinearLayout.LayoutParams logTitleLp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
        );
        logTitleLp.bottomMargin = dp(8);
        logCard.addView(logTitle, logTitleLp);

        log = new TextView(this);
        log.setTextColor(getColorCompat(com.example.medireminder.R.color.text_black));
        log.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        log.setTypeface(Typeface.MONOSPACE);
        log.setBackgroundColor(getColorCompat(com.example.medireminder.R.color.card_surface));
        log.setPadding(dp(8), dp(8), dp(8), dp(8));
        log.setMinHeight(dp(120));
        log.setTextIsSelectable(true);
        android.widget.LinearLayout.LayoutParams logLp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
        );
        logCard.addView(log, logLp);

        android.widget.LinearLayout.LayoutParams logCardLp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
        );
        col.addView(logCard, logCardLp);

        setContentView(root);

        ContentResolver cr = getContentResolver();

        btnInsert.setOnClickListener(v -> {
            ContentValues cv = new ContentValues();
            cv.put("shortName", inputName.getText().toString().isEmpty()?"DemoDrug":inputName.getText().toString());
            Uri ins = cr.insert(BASE, cv);
            append("Inserted: " + ins);
            // Recompute active flags so it appears on the main list immediately
            WorkManager.getInstance(this)
                    .enqueue(new OneTimeWorkRequest.Builder(com.example.medireminder.worker.PrescriptionUpdateWorker.class).build());
        });
        btnQuery.setOnClickListener(v -> {
            String idStr = inputId.getText().toString();
            if (idStr.isEmpty()) { append("Need ID to read"); return; }
            Uri target = Uri.withAppendedPath(BASE, idStr);
            try (Cursor c = cr.query(target, null, null, null, null)) {
                if (c == null) { append("Read returned null"); return; }
                if (!c.moveToFirst()) { append("No drug with id=" + idStr); return; }
                StringBuilder sb = new StringBuilder();
                String[] cols = c.getColumnNames();
                for (String colName : cols) {
                    int idx = c.getColumnIndex(colName);
                    if (idx >= 0) sb.append(colName).append('=').append(c.getString(idx)).append(';');
                }
                append("READ " + idStr + " -> " + sb);
            }
        });
        btnUpdate.setOnClickListener(v -> {
            String idStr = inputId.getText().toString();
            if (idStr.isEmpty()) { append("Need ID"); return; }
            ContentValues up = new ContentValues();
            up.put("description", "Updated via test UI");
            int rows = cr.update(Uri.withAppendedPath(BASE, idStr), up, null, null);
            if (rows == 0) append("No drug found to update id=" + idStr); else append("Updated id=" + idStr);
        });
        btnDelete.setOnClickListener(v -> {
            String idStr = inputId.getText().toString();
            if (idStr.isEmpty()) { append("Need ID"); return; }
            int rows = cr.delete(Uri.withAppendedPath(BASE, idStr), null, null);
            if (rows == 0) append("No drug found to delete id=" + idStr); else append("Deleted id=" + idStr);
        });
    }

    private void append(String s) { log.append(s + "\n"); }

    private void styleBtn(Button b) {
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setLetterSpacing(0.02f);
        int padH = dp(12); int padV = dp(10);
        b.setPadding(padH, padV, padH, padV);

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(getColorCompat(com.example.medireminder.R.color.metallic_blue));
        shape.setCornerRadius(dp(24));

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            ColorStateList rippleColor = ColorStateList.valueOf(Color.parseColor("#33FFFFFF"));
            RippleDrawable ripple = new RippleDrawable(rippleColor, shape, null);
            b.setBackground(ripple);
        } else {
            b.setBackground(shape);
        }
    }

    private int getColorCompat(int id) {
        return androidx.core.content.ContextCompat.getColor(this, id);
    }

    private int dp(int value) {
        return Math.round(getResources().getDisplayMetrics().density * value);
    }

    private void styleInput(EditText e) {
        e.setTextColor(getColorCompat(com.example.medireminder.R.color.text_black));
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        e.setHintTextColor(Color.parseColor("#9AA4B2"));
        e.setPadding(dp(12), dp(10), dp(12), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(10));
        bg.setStroke(dp(1), Color.parseColor("#E5E8F0"));
        e.setBackground(bg);
        android.widget.LinearLayout.LayoutParams lp = new android.widget.LinearLayout.LayoutParams(
                android.widget.LinearLayout.LayoutParams.MATCH_PARENT,
                android.widget.LinearLayout.LayoutParams.WRAP_CONTENT
        );
        e.setLayoutParams(lp);
    }
}
