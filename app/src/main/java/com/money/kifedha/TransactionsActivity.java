package com.money.kifedha;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class TransactionsActivity extends AppCompatActivity {

    private RecyclerView rvAllTransactions;
    private TransactionAdapter adapter;
    private ChipGroup chipGroupTypes;
    private ChipGroup chipGroupMonths;
    private TextView tvCurrentMonth;
    private TextView tvTotalIncome;
    private TextView tvTotalExpenses;
    private TextView tvNetBalance;
    private ImageView ivBack;
    private ImageView ivCalendar;
    private ImageView ivSearch;

    private String currentTypeFilter = "all";
    private String currentMonthFilter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transactions);

        initializeViews();
        setupRecyclerView();
        setupFilters();
        setupClickListeners();
        setupBottomNavigation();
        updateCurrentMonthDisplay();
        populateMonthChips();
        loadAllTransactions();
    }

    private void initializeViews() {
        rvAllTransactions = findViewById(R.id.rv_all_transactions);
        chipGroupTypes = findViewById(R.id.chip_group_filters);
        chipGroupMonths = findViewById(R.id.chip_group_months);
        tvCurrentMonth = findViewById(R.id.tv_current_month);
        tvTotalIncome = findViewById(R.id.tv_total_income);
        tvTotalExpenses = findViewById(R.id.tv_total_expenses);
        tvNetBalance = findViewById(R.id.tv_net_balance);
        ivBack = findViewById(R.id.iv_back);
        ivCalendar = findViewById(R.id.iv_calendar);
        ivSearch = findViewById(R.id.iv_search);
    }

    private void setupRecyclerView() {
        rvAllTransactions.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TransactionAdapter(new ArrayList<>());
        rvAllTransactions.setAdapter(adapter);
    }

    private void setupClickListeners() {
        ivBack.setOnClickListener(v -> {
            Intent intent = new Intent(TransactionsActivity.this, HomeActivity.class);
            startActivity(intent);
            finish();
        });

        ivCalendar.setOnClickListener(v -> {
            // TODO: Implement date picker or calendar view
            // For now, just refresh the current month
            updateCurrentMonthDisplay();
        });

        ivSearch.setOnClickListener(v -> {
            // TODO: Implement search functionality
        });
    }

    private void setupFilters() {
        // Type filter setup
        chipGroupTypes.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.chip_all) {
                currentTypeFilter = "all";
            } else if (checkedId == R.id.chip_income) {
                currentTypeFilter = "income";
            } else if (checkedId == R.id.chip_expenses) {
                currentTypeFilter = "expense";
            }
            loadAllTransactions();
        });

        // Month filter setup
        chipGroupMonths.setOnCheckedChangeListener((group, checkedId) -> {
            Chip selectedChip = findViewById(checkedId);
            if (selectedChip != null) {
                String chipText = selectedChip.getText().toString();
                if (chipText.equals("All Months")) {
                    currentMonthFilter = "all";
                    updateCurrentMonthDisplay();
                } else {
                    currentMonthFilter = chipText;
                    tvCurrentMonth.setText(chipText);
                }
                loadAllTransactions();
            }
        });
    }

    private void updateCurrentMonthDisplay() {
        if (currentMonthFilter.equals("all")) {
            SimpleDateFormat monthFormat = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
            String currentMonth = monthFormat.format(Calendar.getInstance().getTime());
            tvCurrentMonth.setText(currentMonth);
        }
    }

    private void populateMonthChips() {
        Set<String> availableMonths = getAvailableMonths();

        // Clear existing month chips except "All Months"
        Chip allMonthsChip = findViewById(R.id.chip_all_months);
        chipGroupMonths.removeAllViews();
        chipGroupMonths.addView(allMonthsChip);

        // Add month chips dynamically
        for (String month : availableMonths) {
            Chip monthChip = new Chip(this);
            monthChip.setText(month);
            monthChip.setCheckable(true);
            monthChip.setClickable(true);
            monthChip.setChipBackgroundColorResource(R.color.accent_yellow);
            monthChip.setTextColor(getResources().getColor(R.color.black));
            monthChip.setTextSize(12f);

            chipGroupMonths.addView(monthChip);
        }
    }

    private Set<String> getAvailableMonths() {
        Set<String> months = new HashSet<>();
        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);

        String query = "SELECT DISTINCT strftime('%Y-%m', date) as month_year FROM Transactions ORDER BY month_year DESC";
        Cursor cursor = db.rawQuery(query, null);

        SimpleDateFormat inputFormat = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
        SimpleDateFormat outputFormat = new SimpleDateFormat("MMM yyyy", Locale.getDefault());

        if (cursor.moveToFirst()) {
            do {
                try {
                    String monthYear = cursor.getString(0);
                    Calendar cal = Calendar.getInstance();
                    cal.setTime(inputFormat.parse(monthYear));
                    String formattedMonth = outputFormat.format(cal.getTime());
                    months.add(formattedMonth);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();
        return months;
    }

    private void loadAllTransactions() {
        List<TransactionAdapter.Transaction> transactions = new ArrayList<>();
        double totalIncome = 0;
        double totalExpenses = 0;

        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);

        String query = "SELECT date, amount, type, description, category, source FROM Transactions";
        List<String> whereConditions = new ArrayList<>();
        List<String> args = new ArrayList<>();

        // Add type filter condition
        if (!currentTypeFilter.equals("all")) {
            whereConditions.add("type = ?");
            args.add(currentTypeFilter);
        }

        // Add month filter condition
        if (!currentMonthFilter.equals("all")) {
            try {
                SimpleDateFormat inputFormat = new SimpleDateFormat("MMM yyyy", Locale.getDefault());
                SimpleDateFormat outputFormat = new SimpleDateFormat("yyyy-MM", Locale.getDefault());
                Calendar cal = Calendar.getInstance();
                cal.setTime(inputFormat.parse(currentMonthFilter));
                String monthYear = outputFormat.format(cal.getTime());

                whereConditions.add("strftime('%Y-%m', date) = ?");
                args.add(monthYear);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // Build the complete query
        if (!whereConditions.isEmpty()) {
            query += " WHERE " + String.join(" AND ", whereConditions);
        }
        query += " ORDER BY date DESC";

        Cursor cursor = db.rawQuery(query, args.toArray(new String[0]));

        if (cursor.moveToFirst()) {
            do {
                String date = cursor.getString(0);
                double amount = cursor.getDouble(1);
                String type = cursor.getString(2);
                String description = cursor.getString(3);
                String category = cursor.getString(4);
                String source = cursor.getString(5);

                if (type.equals("income")) {
                    totalIncome += amount;
                } else {
                    totalExpenses += amount;
                }

                transactions.add(new TransactionAdapter.Transaction(date, type, amount, description, category, source));
            } while (cursor.moveToNext());
        }

        cursor.close();
        db.close();

        // Update UI
        adapter.updateTransactions(transactions);
        updateSummaryDisplay(totalIncome, totalExpenses);
    }

    private void updateSummaryDisplay(double income, double expenses) {
        double netBalance = income - expenses;

        // Update summary texts
        tvTotalIncome.setText(String.format("Income: +Ksh %,.0f", income));
        tvTotalExpenses.setText(String.format("Expenses: -Ksh %,.0f", expenses));

        // Update net balance with appropriate color
        String balanceText = String.format("Balance: %sKsh %,.0f",
                netBalance >= 0 ? "+" : "", Math.abs(netBalance));
        tvNetBalance.setText(balanceText);
        tvNetBalance.setTextColor(getResources().getColor(
                netBalance >= 0 ? R.color.income_green : R.color.expense_red));
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setSelectedItemId(R.id.nav_transactions);

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                Intent intent = new Intent(TransactionsActivity.this, HomeActivity.class);
                startActivity(intent);
                finish();
                return true;

            } else if (itemId == R.id.nav_transactions) {
                return true;

            } else if (itemId == R.id.nav_add) {
                Intent intent = new Intent(TransactionsActivity.this, AddTransactionActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_categories) {
                Intent intent = new Intent(TransactionsActivity.this, CategoriesActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_settings) {
                Intent intent = new Intent(TransactionsActivity.this, SettingsActivity.class);
                startActivity(intent);
                return true;
            }

            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        populateMonthChips();
        loadAllTransactions();
    }
}