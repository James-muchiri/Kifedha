package com.money.kifedha;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.tabs.TabLayout;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class AddTransactionActivity extends AppCompatActivity {

    private TabLayout tabLayout;
    private EditText etAmount, etWho, etDate, etTime, etReference, etNotes;
    private Spinner spinnerCategory;
    private RadioGroup rgPaymentMethod;
    private TextView tvAmountLabel, tvCategoryLabel, tvPaymentLabel, tvWhoLabel;
    private Button btnSave;

    private String currentTab = "expenses"; // Default tab

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_transaction);

        initializeViews();
        setupTabLayout();
        setupSpinners();
        setupClickListeners();
        setupBottomNavigation();
        setDefaultValues();
        updateUIForTab("expenses"); // Start with expenses tab
    }

    private void initializeViews() {
        tabLayout = findViewById(R.id.tab_layout);
        etAmount = findViewById(R.id.et_amount);
        etWho = findViewById(R.id.et_who);
        etDate = findViewById(R.id.et_date);
        etTime = findViewById(R.id.et_time);
        etReference = findViewById(R.id.et_reference);
        etNotes = findViewById(R.id.et_notes);
        spinnerCategory = findViewById(R.id.spinner_category);
        rgPaymentMethod = findViewById(R.id.rg_payment_method);
        btnSave = findViewById(R.id.btn_save);

        // Labels that change based on tab
        tvAmountLabel = findViewById(R.id.tv_amount_label);
        tvCategoryLabel = findViewById(R.id.tv_category_label);
        tvPaymentLabel = findViewById(R.id.tv_payment_label);
        tvWhoLabel = findViewById(R.id.tv_who_label);
    }

    private void setupTabLayout() {
        tabLayout.addTab(tabLayout.newTab().setText("Income"));
        tabLayout.addTab(tabLayout.newTab().setText("Expenses"));
        tabLayout.addTab(tabLayout.newTab().setText("Savings"));

        // Set Expenses as default selected
        tabLayout.selectTab(tabLayout.getTabAt(1));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0:
                        updateUIForTab("income");
                        break;
                    case 1:
                        updateUIForTab("expenses");
                        break;
                    case 2:
                        updateUIForTab("savings");
                        break;
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void updateUIForTab(String tab) {
        currentTab = tab;

        switch (tab) {
            case "income":
                tvAmountLabel.setText("How much did you receive?");
                tvCategoryLabel.setText("What kind of income is this?");
                tvPaymentLabel.setText("Where did it land?");
                tvWhoLabel.setText("Who sent you the money?");
                setupCategoriesForIncome();
                break;

            case "expenses":
                tvAmountLabel.setText("How much did you spend?");
                tvCategoryLabel.setText("What did you spend on?");
                tvPaymentLabel.setText("Where did you pay from?");
                tvWhoLabel.setText("Who did you pay?");
                setupCategoriesForExpenses();
                break;

            case "savings":
                tvAmountLabel.setText("How much are you moving?");
                tvCategoryLabel.setText("Which goal are you saving for?");
                tvPaymentLabel.setText("Where's it going back to?");
                tvWhoLabel.setText("Type");
                setupCategoriesForSavings();
                break;
        }

        // Clear form when switching tabs
        clearForm();
    }

    private void setupSpinners() {
        setupCategoriesForExpenses(); // Default
    }

    private void setupCategoriesForIncome() {
        String[] categories = {
                "Select a category",
                "Salary", "Freelance", "Business", "Investment",
                "Gift", "Refund", "Other Income"
        };
        updateSpinner(categories);
    }

    private void setupCategoriesForExpenses() {
        String[] categories = {
                "Select a category",
                "Food & Drink", "Shopping", "Transport", "Entertainment",
                "Bills & Utilities", "Healthcare", "Education", "Rent",
                "Groceries", "Other Expenses"
        };
        updateSpinner(categories);
    }

    private void setupCategoriesForSavings() {
        String[] categories = {
                "Select a category",
                "Emergency Fund", "Vacation", "House", "Car",
                "Education", "Investment", "Retirement", "Other Goals"
        };
        updateSpinner(categories);
    }

    private void updateSpinner(String[] categories) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categories);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
    }

    private void setDefaultValues() {
        // Set current date and time
        LocalDate today = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            today = LocalDate.now();
        }
        LocalTime now = null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            now = LocalTime.now();
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            etDate.setText(today.format(DateTimeFormatter.ofPattern("MM/dd/yyyy")));
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            etTime.setText(now.format(DateTimeFormatter.ofPattern("HH:mm")));
        }

        // Set M-Pesa as default payment method
        rgPaymentMethod.check(R.id.rb_mpesa);
    }

    private void setupClickListeners() {
        btnSave.setOnClickListener(v -> saveTransaction());
    }

    private void saveTransaction() {
        // Validation
        String amountStr = etAmount.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem().toString();
        String who = etWho.getText().toString().trim();
        String date = etDate.getText().toString().trim();
        String time = etTime.getText().toString().trim();
        String reference = etReference.getText().toString().trim();
        String notes = etNotes.getText().toString().trim();

        if (amountStr.isEmpty()) {
            etAmount.setError("Amount is required");
            etAmount.requestFocus();
            return;
        }

        if (category.equals("Select a category")) {
            Toast.makeText(this, "Please select a category", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            double amount = Double.parseDouble(amountStr);
            if (amount <= 0) {
                etAmount.setError("Amount must be greater than 0");
                etAmount.requestFocus();
                return;
            }

            // Get payment method
            String paymentMethod;
            int checkedId = rgPaymentMethod.getCheckedRadioButtonId();
            if (checkedId == R.id.rb_mpesa) {
                paymentMethod = "M-Pesa";
            } else if (checkedId == R.id.rb_bank) {
                paymentMethod = "Bank";
            } else {
                paymentMethod = "Cash";
            }

            // Convert date to database format
            String dbDate = convertDateToDBFormat(date);

            // Determine transaction type
            String type;
            switch (currentTab) {
                case "income":
                    type = "income";
                    break;
                case "savings":
                    type = "savings";
                    break;
                default:
                    type = "expense";
                    break;
            }

            // Save to database
            saveToDatabase(dbDate, amount, type, who, category, paymentMethod, time, reference, notes);

        } catch (NumberFormatException e) {
            etAmount.setError("Invalid amount format");
            etAmount.requestFocus();
        }
    }

    @SuppressLint("NewApi")
    private String convertDateToDBFormat(String date) {
        try {
            // Convert MM/dd/yyyy to yyyy-MM-dd
            String[] parts = date.split("/");
            if (parts.length == 3) {
                String month = parts[0].length() == 1 ? "0" + parts[0] : parts[0];
                String day = parts[1].length() == 1 ? "0" + parts[1] : parts[1];
                String year = parts[2];
                return year + "-" + month + "-" + day;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }

            return LocalDate.now().toString();

    }

    private void saveToDatabase(String date, double amount, String type, String description,
                                String category, String source, String time, String reference, String notes) {
        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);

        try {
            // Enhanced insert with additional fields
            db.execSQL(
                    "INSERT INTO Transactions (date, amount, type, description, category, source, raw_sms) VALUES (?, ?, ?, ?, ?, ?, ?)",
                    new String[]{
                            date,
                            String.valueOf(amount),
                            type,
                            description.isEmpty() ? category : description,
                            category,
                            source,
                            String.format("Manual entry - Time: %s, Reference: %s, Notes: %s", time, reference, notes)
                    }
            );

            Toast.makeText(this, "Transaction saved successfully!", Toast.LENGTH_SHORT).show();
            clearForm();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error saving transaction: " + e.getMessage(), Toast.LENGTH_LONG).show();
        } finally {
            db.close();
        }
    }

    private void clearForm() {
        etAmount.setText("");
        etWho.setText("");
        etReference.setText("");
        etNotes.setText("");
        spinnerCategory.setSelection(0);
        rgPaymentMethod.check(R.id.rb_mpesa);
        setDefaultValues(); // Reset date/time
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);

        // Set Home as selected by default
        bottomNav.setSelectedItemId(R.id.nav_home);

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                // Navigate to transactions activity
                Intent intent = new Intent(AddTransactionActivity.this, HomeActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_transactions) {
                // Navigate to transactions activity
                Intent intent = new Intent(AddTransactionActivity.this, TransactionsActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_add) {
                // Navigate to add transaction activity
                Intent intent = new Intent(AddTransactionActivity.this, AddTransactionActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_categories) {
                // Navigate to categories activity
                Intent intent = new Intent(AddTransactionActivity.this, CategoriesActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_settings) {
                // Navigate to settings activity
                Intent intent = new Intent(AddTransactionActivity.this, SettingsActivity.class);
                startActivity(intent);
                return true;
            }

            return false;
        });
    }
}