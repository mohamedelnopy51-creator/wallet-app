package com.example.wallet;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

// سجل كل المعاملات، الأحدث الأول
public class HistoryActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Session.unlocked) {
            startActivity(new android.content.Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_history);

        Store store = new Store(this);
        LinearLayout list = findViewById(R.id.historyList);
        TextView empty = findViewById(R.id.historyEmpty);
        TextView count = findViewById(R.id.historyCount);

        List<Store.Tx> all = store.transactions();
        count.setText(getString(R.string.tx_count, all.size()));

        for (Store.Tx tx : all) {
            list.addView(Ui.txRow(this, store, tx, list));
        }
        empty.setVisibility(all.isEmpty() ? View.VISIBLE : View.GONE);

        findViewById(R.id.backButton).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
    }
}
