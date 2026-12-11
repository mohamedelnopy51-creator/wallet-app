package com.example.wallet;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

// شاشة التحويل: تختار من أنهي حساب، والمبلغ، والتطبيق بيتأكد إن الرصيد كافي قبل ما يتم التحويل
public class TransferActivity extends Activity {

    private Store store;
    private List<Store.Account> accounts;
    private String fromId;
    private TextView toLabel;
    private TextView balanceHint;
    private TextView errorText;
    private EditText amountInput;
    private EditText noteInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.unlocked) {
            startActivity(new android.content.Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_transfer);

        store = new Store(this);
        accounts = store.accounts();
        if (accounts.size() < 2) {
            finish();
            return;
        }

        toLabel = findViewById(R.id.toLabel);
        balanceHint = findViewById(R.id.balanceHint);
        errorText = findViewById(R.id.transferError);
        amountInput = findViewById(R.id.amountInput);
        noteInput = findViewById(R.id.noteInput);
        RadioGroup group = findViewById(R.id.fromGroup);

        fromId = accounts.get(0).id;
        for (int i = 0; i < accounts.size(); i++) {
            final Store.Account account = accounts.get(i);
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
                if (checked != null) {
                    fromId = (String) checked.getTag();
                    refreshLabels();
                }
            }
        });
        refreshLabels();

        findViewById(R.id.backButton).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.confirmButton).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                submit();
            }
        });
    }

    private String otherId() {
        for (Store.Account account : accounts) {
            if (!account.id.equals(fromId)) return account.id;
        }
        return null;
    }

    private void refreshLabels() {
        Store.Account from = store.account(fromId);
        Store.Account to = store.account(otherId());
        if (from == null || to == null) return;
        toLabel.setText(getString(R.string.to_account_label, to.name));
        balanceHint.setText(getString(R.string.available_in, from.name,
                getString(R.string.money, Fmt.money(from.cents), getString(R.string.currency))));
        errorText.setVisibility(View.GONE);
    }

    private void submit() {
        long cents = Fmt.parseCents(amountInput.getText().toString());
        if (cents <= 0) {
            errorText.setText(R.string.err_amount);
            errorText.setVisibility(View.VISIBLE);
            return;
        }
        Store.Account from = store.account(fromId);
        if (from == null || from.cents < cents) {
            errorText.setText(R.string.err_balance);
            errorText.setVisibility(View.VISIBLE);
            return;
        }
        if (store.transfer(fromId, otherId(), cents, noteInput.getText().toString()) == null) {
            errorText.setText(R.string.err_balance);
            errorText.setVisibility(View.VISIBLE);
            return;
        }
        Toast.makeText(this, R.string.success_transfer, Toast.LENGTH_SHORT).show();
        finish();
    }
}
