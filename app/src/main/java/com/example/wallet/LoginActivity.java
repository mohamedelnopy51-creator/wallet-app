package com.example.wallet;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

// شاشة الدخول: أول مرة بتعمل رمز سري، وبعد كده بتطلب الرمز في كل مرة تفتح التطبيق
public class LoginActivity extends Activity {

    private static final int MODE_ENTER = 0;
    private static final int MODE_SETUP = 1;
    private static final int MODE_CONFIRM = 2;

    private Store store;
    private int mode = MODE_ENTER;
    private String firstPin = "";
    private final StringBuilder typed = new StringBuilder();
    private final Handler handler = new Handler(Looper.getMainLooper());

    private TextView loginTitle;
    private TextView loginError;
    private LinearLayout dots;
    private boolean busy = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        store = new Store(this);
        store.seedIfNeeded(getString(R.string.account_main), getString(R.string.account_savings));

        loginTitle = findViewById(R.id.loginTitle);
        loginError = findViewById(R.id.loginError);
        dots = findViewById(R.id.loginDots);
        GridLayout keypad = findViewById(R.id.loginKeypad);

        buildDots();
        buildKeypad(keypad);

        mode = store.hasPin() ? MODE_ENTER : MODE_SETUP;
        applyMode();

        findViewById(R.id.resetButton).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                askToWipe();
            }
        });
    }

    private void applyMode() {
        if (mode == MODE_SETUP) {
            loginTitle.setText(R.string.login_setup_title);
        } else if (mode == MODE_CONFIRM) {
            loginTitle.setText(R.string.login_confirm_title);
        } else {
            loginTitle.setText(R.string.login_title);
        }
        loginError.setText("");
        View reset = findViewById(R.id.resetButton);
        if (reset != null) {
            reset.setVisibility(mode == MODE_ENTER ? View.VISIBLE : View.GONE);
        }
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void buildDots() {
        dots.removeAllViews();
        for (int i = 0; i < 4; i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(14), dp(14));
            lp.setMargins(dp(8), 0, dp(8), 0);
            dot.setLayoutParams(lp);
            dot.setBackgroundResource(R.drawable.bg_dot_off);
            dots.addView(dot);
        }
        refreshDots();
    }

    private void refreshDots() {
        for (int i = 0; i < dots.getChildCount(); i++) {
            dots.getChildAt(i).setBackgroundResource(
                    i < typed.length() ? R.drawable.bg_dot_on : R.drawable.bg_dot_off);
        }
    }

    private void buildKeypad(GridLayout pad) {
        String delete = getString(R.string.key_delete);
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "", "0", delete};
        for (int i = 0; i < keys.length; i++) {
            final String key = keys[i];
            if (key.length() == 0) continue;

            TextView button = new TextView(this);
            button.setText(key);
            button.setTextColor(getResources().getColor(R.color.white));
            button.setTextSize(delete.equals(key) ? 16 : 24);
            button.setTypeface(button.getTypeface(), android.graphics.Typeface.BOLD);
            button.setGravity(Gravity.CENTER);
            button.setBackgroundResource(R.drawable.bg_key);
            button.setClickable(true);
            button.setFocusable(true);
            button.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    onKey(key);
                }
            });

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.rowSpec = GridLayout.spec(i / 3);
            lp.columnSpec = GridLayout.spec(i % 3, 1f);
            lp.width = 0;
            lp.height = dp(58);
            lp.setMargins(dp(5), dp(5), dp(5), dp(5));
            pad.addView(button, lp);
        }
    }

    private void onKey(String key) {
        if (busy) return;
        loginError.setText("");

        if (key.equals(getString(R.string.key_delete))) {
            if (typed.length() > 0) {
                typed.deleteCharAt(typed.length() - 1);
                refreshDots();
            }
            return;
        }
        if (typed.length() >= 4) return;

        typed.append(key);
        refreshDots();
        if (typed.length() == 4) {
            busy = true;
            handler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    submit();
                }
            }, 150);
        }
    }

    private void submit() {
        final String pin = typed.toString();
        typed.setLength(0);

        if (mode == MODE_SETUP) {
            firstPin = pin;
            mode = MODE_CONFIRM;
            applyMode();
            refreshDots();
            busy = false;
            return;
        }

        if (mode == MODE_CONFIRM) {
            if (pin.equals(firstPin)) {
                store.setPin(pin);
                Session.unlocked = true;
                goHome();
            } else {
                firstPin = "";
                mode = MODE_SETUP;
                applyMode();
                loginError.setText(R.string.pin_mismatch);
                refreshDots();
                busy = false;
            }
            return;
        }

        if (store.checkPin(pin)) {
            Session.unlocked = true;
            goHome();
        } else {
            loginError.setText(R.string.pin_wrong);
            refreshDots();
            busy = false;
        }
    }

    private void askToWipe() {
        new android.app.AlertDialog.Builder(this)
                .setTitle(R.string.forgot_title)
                .setMessage(R.string.forgot_message)
                .setPositiveButton(R.string.forgot_yes, new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        store.wipe();
                        typed.setLength(0);
                        firstPin = "";
                        mode = MODE_SETUP;
                        store.seedIfNeeded(getString(R.string.account_main), getString(R.string.account_savings));
                        applyMode();
                        refreshDots();
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void goHome() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    @Override
    public void onBackPressed() {
        if (mode == MODE_CONFIRM) {
            firstPin = "";
            mode = MODE_SETUP;
            typed.setLength(0);
            applyMode();
            refreshDots();
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
