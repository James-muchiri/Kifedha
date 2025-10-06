package com.money.kifedha;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder> {

    private List<Transaction> transactions;
    private Context context;

    public TransactionAdapter(List<Transaction> transactions) {
        this.transactions = transactions;
    }

    @NonNull
    @Override
    public TransactionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        context = parent.getContext();
        View view = LayoutInflater.from(context).inflate(R.layout.item_transaction, parent, false);
        return new TransactionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TransactionViewHolder holder, int position) {
        Transaction transaction = transactions.get(position);

        // Set description
        holder.tvDescription.setText(transaction.getDescription());

        // Set category
        holder.tvCategory.setText(transaction.getCategory());

        // Set source/payment method
        holder.tvSource.setText(transaction.getSource());

        // Set amount with proper formatting and color
        String formattedAmount;
        if (transaction.getType().equals("income")) {
            formattedAmount = String.format("+%,.0f/-", transaction.getAmount());
            holder.tvAmount.setTextColor(context.getResources().getColor(R.color.income_green));
        } else {
            formattedAmount = String.format("-%,.0f/-", transaction.getAmount());
            holder.tvAmount.setTextColor(context.getResources().getColor(R.color.expense_red));
        }
        holder.tvAmount.setText(formattedAmount);

        // Set formatted date
        holder.tvDate.setText(formatDate(transaction.getDate()));

        // Set category icon and background color
        setCategoryIcon(holder, transaction);
    }

    private void setCategoryIcon(TransactionViewHolder holder, Transaction transaction) {
        String category = transaction.getCategory().toLowerCase();
        int iconRes;
        int backgroundColor;

        // Set icon based on category
        switch (category) {
            case "shopping":
                iconRes = R.drawable.ic_shopping;
                backgroundColor = R.color.expense_red;
                break;
            case "food & drink":
            case "food":
                iconRes = R.drawable.ic_food;
                backgroundColor = R.color.expense_red;
                break;
            case "salary":
            case "personal income":
                iconRes = R.drawable.ic_money_in;
                backgroundColor = R.color.income_green;
                break;
            case "chama":
            case "savings":
                iconRes = R.drawable.ic_savings;
                backgroundColor = R.color.accent_yellow;
                break;
            case "transport":
                iconRes = R.drawable.ic_transport;
                backgroundColor = R.color.expense_red;
                break;
            case "entertainment":
                iconRes = R.drawable.ic_entertainment;
                backgroundColor = R.color.expense_red;
                break;
            case "bills":
            case "utilities":
                iconRes = R.drawable.ic_bills;
                backgroundColor = R.color.expense_red;
                break;
            default:
                iconRes = transaction.getType().equals("income") ?
                        R.drawable.ic_money_in : R.drawable.ic_money_out;
                backgroundColor = transaction.getType().equals("income") ?
                        R.color.income_green : R.color.expense_red;
                break;
        }

        holder.ivCategoryIcon.setImageResource(iconRes);

        // Set background color on the icon container
        holder.ivCategoryIcon.setBackgroundColor(
                context.getResources().getColor(backgroundColor));
    }

    private String formatDate(String dateString) {
        try {
            SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date date = inputFormat.parse(dateString);

            Calendar cal = Calendar.getInstance();
            cal.setTime(date);

            Calendar today = Calendar.getInstance();
            Calendar yesterday = Calendar.getInstance();
            yesterday.add(Calendar.DAY_OF_YEAR, -1);

            if (cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR) &&
                    cal.get(Calendar.YEAR) == today.get(Calendar.YEAR)) {
                return "Today";
            } else if (cal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR) &&
                    cal.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR)) {
                return "Yesterday";
            } else {
                SimpleDateFormat outputFormat = new SimpleDateFormat("d MMM", Locale.getDefault());
                return outputFormat.format(date);
            }
        } catch (ParseException e) {
            e.printStackTrace();
            return dateString;
        }
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    public void updateTransactions(List<Transaction> newTransactions) {
        this.transactions = newTransactions;
        notifyDataSetChanged();
    }

    public static class TransactionViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCategoryIcon;
        LinearLayout llIconContainer;
        TextView tvDescription;
        TextView tvCategory;
        TextView tvSource;
        TextView tvAmount;
        TextView tvDate;

        public TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            ivCategoryIcon = itemView.findViewById(R.id.iv_category_icon);
            tvDescription = itemView.findViewById(R.id.tv_description);
            tvCategory = itemView.findViewById(R.id.tv_category);
            tvSource = itemView.findViewById(R.id.tv_source);
            tvAmount = itemView.findViewById(R.id.tv_amount);
            tvDate = itemView.findViewById(R.id.tv_date);
        }
    }

    public static class Transaction {
        private String date;
        private String type;
        private double amount;
        private String description;
        private String category;
        private String source;

        public Transaction(String date, String type, double amount, String description,
                           String category, String source) {
            this.date = date;
            this.type = type;
            this.amount = amount;
            this.description = description;
            this.category = category;
            this.source = source;
        }

        // Getters
        public String getDate() { return date; }
        public String getType() { return type; }
        public double getAmount() { return amount; }
        public String getDescription() { return description; }
        public String getCategory() { return category; }
        public String getSource() { return source; }
    }
}