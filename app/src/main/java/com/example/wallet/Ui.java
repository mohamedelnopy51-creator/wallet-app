package com.example.wallet;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

// رسم صف الحركة الواحدة، مستخدم في الشاشة الرئيسية وفي السجل
public class Ui {

    public static String accountName(Store store, String id) {
        Store.Account a = store.account(id);
        return a == null ? "" : a.name;
    }

    public static View txRow(Activity ctx, Store store, Store.Tx tx, ViewGroup parent) {
        View row = LayoutInflater.from(ctx).inflate(R.layout.item_transaction, parent, false);
        TextView badge = row.findViewById(R.id.txBadge);
        TextView title = row.findViewById(R.id.txTitle);
        TextView sub = row.findViewById(R.id.txSub);
        TextView amount = row.findViewById(R.id.txAmount);

        String currency = ctx.getString(R.string.currency);
        if (Store.KIND_DEPOSIT.equals(tx.kind)) {
            badge.setText(R.string.tx_badge_deposit);
            badge.setBackgroundResource(R.drawable.bg_badge_in);
            title.setText(R.string.tx_deposit);
            sub.setText(ctx.getString(R.string.into, accountName(store, tx.to)) + "  -  " + Fmt.date(tx.ts));
            amount.setText("+ " + ctx.getString(R.string.money, Fmt.money(tx.cents), currency));
            amount.setTextColor(ctx.getResources().getColor(R.color.green));
        } else {
            badge.setText(R.string.tx_badge_transfer);
            badge.setBackgroundResource(R.drawable.bg_badge_out);
            title.setText(R.string.tx_transfer);
            sub.setText(ctx.getString(R.string.from_to, accountName(store, tx.from), accountName(store, tx.to))
                    + "  -  " + Fmt.date(tx.ts));
            amount.setText(ctx.getString(R.string.money, Fmt.money(tx.cents), currency));
            amount.setTextColor(ctx.getResources().getColor(R.color.text));
        }
        if (tx.note != null && tx.note.trim().length() > 0) {
            sub.setText(sub.getText() + "  -  " + tx.note.trim());
        }
        return row;
    }
}
