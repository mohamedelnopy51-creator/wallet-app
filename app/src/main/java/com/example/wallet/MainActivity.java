package com.example.wallet;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

// الشاشة الرئيسية: إجمالي الرصيد، الحسابين، آخر الحركات، وأزرار التحويل والإيداع والسجل
public class MainActivity extends Activity {

    private Store store;
    private TextView totalText;
    private LinearLayout accountsContainer;
    private LinearLayout txContainer;
    private TextView emptyText;
    private boolean ready = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.unlocked) {
            goLogin();
            return;
        }
        setContentView(R.layout.activity_main);
        ready = true;

        store = new Store(this);
        store.seedIfNeeded(getString(R.string.account_main), getString(R.string.account_savings));

        totalText = findViewById(R.id.totalText);
        accountsContainer = findViewById(R.id.accountsContainer);
        txContainer = findViewById(R.id.txContainer);
        emptyText = findViewById(R.id.emptyText);

        findViewById(R.id.transferButton).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, TransferActivity.class));
            }
        });
        findViewById(R.id.depositButton).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showDepositDialog();
            }
        });
        findViewById(R.id.historyButton).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, HistoryActivity.class));
            }
        });
        findViewById(R.id.viewAllButton).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, HistoryActivity.class));
            }
        });
        findViewById(R.id.lockButton).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Session.unlocked = false;
                goLogin();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!ready) return;
        if (!Session.unlocked) {
            goLogin();
            return;
        }
        render();
    }

    private void goLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }

    private void render() {
        String currency = getString(R.string.currency);
        totalText.setText(getString(R.string.money, Fmt.money(store.total()), currency));

        List<Store.Account> accounts = store.accounts();
        accountsContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(this);
        for (int i = 0; i < accounts.size(); i++) {
            Store.Account account = accounts.get(i);
            View card = inflater.inflate(R.layout.item_account, accountsContainer, false);
            TextView name = card.findViewById(R.id.accName);
            TextView balance = card.findViewById(R.id.accBalance);
            View box = card.findViewById(R.id.accBox);
            name.setText(account.name);
            balance.setText(getString(R.string.money, Fmt.money(account.cents), currency));
            box.setBackgroundResource(i == 0 ? R.drawable.bg_card : R.drawable.bg_card_soft);
            accountsContainer.addView(card);
        }

        List<Store.Tx> all = store.transactions();
        txContainer.removeAllViews();
        int shown = 0;
        for (Store.Tx tx : all) {
            if (shown >= 5) break;
            txContainer.addView(Ui.txRow(this, store, tx, txContainer));
            shown++;
        }
        emptyText.setVisibility(all.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void showDepositDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_deposit, null);
        final RadioGroup group = view.findViewById(R.id.depGroup);
        final EditText amount = view.findViewById(R.id.depAmount);
        final TextView error = view.findViewById(R.id.depError);

        List<Store.Account> accounts = store.accounts();
        final String[] chosen = {accounts.isEmpty() ? null : accounts.get(0).id};
        for (int i = 0; i < accounts.size(); i++) {
            Store.Account account = accounts.get(i);
            RadioButton button = new RadioButton(this);
            button.setId(View.generateViewId());
            button.setText(account.name);
            button.setTag(account.id);
            group.addView(button);
            if (i == 0) button.setChecked(true);
        }
        group.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup g, int id) {
                View checked = g.findViewById(id);
                if (checked != null) chosen[0] = (String) checked.getTag();
            }
        });

        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.deposit_title)
                .setView(view)
                .setPositiveButton(R.string.deposit_confirm, null)
                .setNegativeButton(R.string.cancel, null)
                .create();

        dialog.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
            @Override
            public void onShow(android.content.DialogInterface d) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        long cents = Fmt.parseCents(amount.getText().toString());
                        if (cents <= 0) {
                            error.setVisibility(View.VISIBLE);
                            return;
                        }
                        if (store.deposit(chosen[0], cents, "") == null) {
                            error.setVisibility(View.VISIBLE);
                            return;
                        }
                        dialog.dismiss();
                        render();
                        Toast.makeText(MainActivity.this, R.string.success_deposit, Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
        dialog.show();
    }
}
