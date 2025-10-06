package com.money.kifedha;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CategoriesActivity extends AppCompatActivity {

    private RecyclerView rvCategories;
    private CategoryAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_categories);

        initializeViews();
        setupRecyclerView();
        setupBottomNavigation();
        loadCategories();
    }

    private void initializeViews() {
        rvCategories = findViewById(R.id.rv_categories);
    }

    private void setupRecyclerView() {
        rvCategories.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CategoryAdapter();
        rvCategories.setAdapter(adapter);
    }

    private void loadCategories() {
        Map<String, CategoryData> categoryMap = new HashMap<>();

        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);

        Cursor cursor = db.rawQuery("SELECT category, type, amount FROM Transactions", null);

        if (cursor.moveToFirst()) {
            do {
                String category = cursor.getString(0);
                String type = cursor.getString(1);
                double amount = cursor.getDouble(2);

                if (category == null || category.isEmpty()) {
                    category = "Other";
                }

                CategoryData data = categoryMap.get(category);
                if (data == null) {
                    data = new CategoryData(category);
                    categoryMap.put(category, data);
                }

                data.transactionCount++;
                if (type.equals("income")) {
                    data.totalIncome += amount;
                } else {
                    data.totalExpenses += amount;
                }

            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        List<CategoryData> categories = new ArrayList<>(categoryMap.values());
        categories.sort((a, b) -> Double.compare(b.getTotalAmount(), a.getTotalAmount()));

        adapter.updateCategories(categories);
    }



    // Category Data Model
    public static class CategoryData {
        public String name;
        public double totalIncome;
        public double totalExpenses;
        public int transactionCount;

        public CategoryData(String name) {
            this.name = name;
            this.totalIncome = 0;
            this.totalExpenses = 0;
            this.transactionCount = 0;
        }

        public double getTotalAmount() {
            return totalIncome - totalExpenses;
        }

        public String getCategoryIcon() {
            switch (name.toLowerCase()) {
                case "salary": return "💰";
                case "shopping": return "🛒";
                case "transport": return "🚗";
                case "food & drink": return "🍕";
                case "rent": return "🏠";
                case "business": return "💼";
                case "healthcare": return "🏥";
                case "entertainment": return "🎬";
                default: return "📊";
            }
        }

        public int getCategoryColor() {
            switch (name.toLowerCase()) {
                case "salary": return android.R.color.holo_green_dark;
                case "shopping": return android.R.color.holo_purple;
                case "transport": return android.R.color.holo_blue_dark;
                case "food & drink": return android.R.color.holo_orange_dark;
                case "rent": return android.R.color.holo_red_dark;
                case "business": return android.R.color.holo_green_light;
                default: return android.R.color.darker_gray;
            }
        }
    }

    // Category Adapter
    public class CategoryAdapter extends RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder> {
        private List<CategoryData> categories = new ArrayList<>();

        public void updateCategories(List<CategoryData> categories) {
            this.categories = categories;
            notifyDataSetChanged();
        }

        @Override
        public CategoryViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_category, parent, false);
            return new CategoryViewHolder(view);
        }

        @Override
        public void onBindViewHolder(CategoryViewHolder holder, int position) {
            CategoryData category = categories.get(position);

            holder.tvCategoryName.setText(category.name);
            holder.tvCategoryIcon.setText(category.getCategoryIcon());
            holder.tvTransactionCount.setText(category.transactionCount + " transactions");

            double netAmount = category.getTotalAmount();
            String amountText = String.format("Ksh %,.0f", Math.abs(netAmount));

            if (netAmount >= 0) {
                holder.tvAmount.setText("+" + amountText);
                holder.tvAmount.setTextColor(getResources().getColor(R.color.income_green));
            } else {
                holder.tvAmount.setText("-" + amountText);
                holder.tvAmount.setTextColor(getResources().getColor(R.color.expense_red));
            }

            // Show breakdown if category has both income and expenses
            if (category.totalIncome > 0 && category.totalExpenses > 0) {
                holder.tvBreakdown.setVisibility(View.VISIBLE);
                holder.tvBreakdown.setText(String.format("In: Ksh %,.0f | Out: Ksh %,.0f",
                        category.totalIncome, category.totalExpenses));
            } else {
                holder.tvBreakdown.setVisibility(View.GONE);
            }
        }

        @Override
        public int getItemCount() {
            return categories.size();
        }

        public class CategoryViewHolder extends RecyclerView.ViewHolder {
            TextView tvCategoryIcon, tvCategoryName, tvAmount, tvTransactionCount, tvBreakdown;

            public CategoryViewHolder(View itemView) {
                super(itemView);
                tvCategoryIcon = itemView.findViewById(R.id.tv_category_icon);
                tvCategoryName = itemView.findViewById(R.id.tv_category_name);
                tvAmount = itemView.findViewById(R.id.tv_amount);
                tvTransactionCount = itemView.findViewById(R.id.tv_transaction_count);
                tvBreakdown = itemView.findViewById(R.id.tv_breakdown);
            }
        }
    }


    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);

        // Set Home as selected by default
        bottomNav.setSelectedItemId(R.id.nav_home);

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                // Navigate to transactions activity
                Intent intent = new Intent(CategoriesActivity.this, HomeActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_transactions) {
                // Navigate to transactions activity
                Intent intent = new Intent(CategoriesActivity.this, TransactionsActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_add) {
                // Navigate to add transaction activity
                Intent intent = new Intent(CategoriesActivity.this, AddTransactionActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_categories) {
                // Navigate to categories activity
                Intent intent = new Intent(CategoriesActivity.this, CategoriesActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_settings) {
                // Navigate to settings activity
                Intent intent = new Intent(CategoriesActivity.this, SettingsActivity.class);
                startActivity(intent);
                return true;
            }

            return false;
        });
    }
}