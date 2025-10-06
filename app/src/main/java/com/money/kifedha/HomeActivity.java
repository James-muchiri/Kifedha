package com.money.kifedha;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.provider.Telephony;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class HomeActivity extends AppCompatActivity {

    private static final int SMS_PERMISSION_REQUEST_CODE = 100;
    private LinearLayout emptyStateLayout, transactionLayout;
    private TransactionAdapter adapter;
    private TextView tvIncomeAmount, tvExpenseAmount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        createTransactionsTable();
        initializeViews();
        setupRecyclerView();
        setupClickListeners();
        setupBottomNavigation(); // Add this line


        // Check SMS permission and load transactions
        checkAndLoadTransactions();
    }

    private void initializeViews() {
        TextView tvGreeting = findViewById(R.id.tv_greeting);
        emptyStateLayout = findViewById(R.id.empty_state_layout);
        transactionLayout = findViewById(R.id.transaction_layout);
        tvIncomeAmount = findViewById(R.id.tv_income_amount);
        tvExpenseAmount = findViewById(R.id.tv_expense_amount);

        String preferredName = getSavedProfileName();
        if (preferredName != null && !preferredName.isEmpty()) {
            tvGreeting.setText("Hi " + preferredName + ",");
        } else {
            tvGreeting.setText("Hi Kifedha User ,"); // Default as shown in your screenshot
        }
    }

    private void setupRecyclerView() {
        RecyclerView rvTransactions = findViewById(R.id.rv_transactions);
        rvTransactions.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TransactionAdapter(new ArrayList<>());
        rvTransactions.setAdapter(adapter);
    }

    // Update your button click listeners
    private void setupClickListeners() {
        Button btnReload = findViewById(R.id.btn_reload);
        Button btnAddTransaction = findViewById(R.id.btn_add_transaction);

        btnReload.setOnClickListener(v -> {
            readSMSAndRefresh(); // This will clear test data and read real SMS
        });

        btnAddTransaction.setOnClickListener(v -> {
            Toast.makeText(this, "Add transaction feature coming soon!", Toast.LENGTH_SHORT).show();
        });

        // Clear data button for testing
        Button btnAddTestData = findViewById(R.id.btn_add_test_data);
        if (btnAddTestData != null) {
            btnAddTestData.setText("Fetch New Sms");
            btnAddTestData.setOnClickListener(v -> {
                readSMSAndRefresh();
            });
        }
    }
    private void createTransactionsTable() {
        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);

        // Create enhanced transactions table
        db.execSQL("CREATE TABLE IF NOT EXISTS Transactions (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "date TEXT, " +
                "amount REAL, " +
                "type TEXT, " +
                "description TEXT, " +
                "category TEXT, " +
                "source TEXT DEFAULT 'M-Pesa', " +
                "raw_sms TEXT, " +
                "phone_number TEXT, " +
                "created_at DATETIME DEFAULT CURRENT_TIMESTAMP" +
                ")");

        // Create profile table if it doesn't exist
        db.execSQL("CREATE TABLE IF NOT EXISTS Profile (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "name TEXT, " +
                "phone TEXT, " +
                "created_at DATETIME DEFAULT CURRENT_TIMESTAMP" +
                ")");

        // Add new columns to existing table if they don't exist
        String[] newColumns = {"description", "category", "source", "raw_sms", "phone_number"};
        for (String column : newColumns) {
            try {
                if (column.equals("source")) {
                    db.execSQL("ALTER TABLE Transactions ADD COLUMN " + column + " TEXT DEFAULT 'M-Pesa'");
                } else {
                    db.execSQL("ALTER TABLE Transactions ADD COLUMN " + column + " TEXT");
                }
            } catch (Exception e) {
                // Column might already exist, ignore error
            }
        }

        db.close();
    }

    private void checkAndLoadTransactions() {
        if (hasSMSPermission()) {
            saveAndDisplayTransactions();
        } else {
            requestSMSPermission();
        }
    }

    private boolean hasSMSPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestSMSPermission() {
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.READ_SMS},
                SMS_PERMISSION_REQUEST_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == SMS_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "SMS permission granted! Reading messages...", Toast.LENGTH_SHORT).show();
                saveAndDisplayTransactions();
            } else {
                Toast.makeText(this, "SMS permission required to read M-Pesa messages", Toast.LENGTH_LONG).show();
                // Show transactions without SMS data
                displayTransactionSummary();
            }
        }
    }

    private void saveAndDisplayTransactions() {
        if (hasSMSPermission()) {
            saveTransactionsFromSMS();
        }
        displayTransactionSummary();
    }


    // Enhanced SMS reading method with better message detection
    private void saveTransactionsFromSMS() {
        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);
        int newTransactionsCount = 0;
        int totalSMSChecked = 0;

        try {
            Cursor cursor = getContentResolver().query(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    new String[]{Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.ADDRESS},
                    null, null,
                    Telephony.Sms.DATE + " DESC LIMIT 1000000"
            );

            if (cursor != null && cursor.moveToFirst()) {
                Pattern[] patterns = getFinancialServicePatterns();

                do {
                    totalSMSChecked++;
                    String body = cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.BODY));
                    long dateMillis = cursor.getLong(cursor.getColumnIndexOrThrow(Telephony.Sms.DATE));
                    String address = cursor.getString(cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS));

                    // Enhanced financial message detection
                    if (!isFinancialMessage(body)) {
                        continue;
                    }

                    android.util.Log.d("SMS_DEBUG", "Processing Financial SMS from " + address + ": " + body.substring(0, Math.min(100, body.length())) + "...");

                    // Use the enhanced parsing method
                    if (parseTransaction(body, address, patterns, db)) {
                        newTransactionsCount++;
                    }

                } while (cursor.moveToNext());
                cursor.close();
            }

            String message;
            if (newTransactionsCount > 0) {
                message = "Found " + newTransactionsCount + " financial transactions from " + totalSMSChecked + " SMS messages!";
            } else {
                message = "No new financial transactions found in " + totalSMSChecked + " messages.";
            }
            Toast.makeText(this, message, Toast.LENGTH_LONG).show();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error reading SMS: " + e.getMessage(), Toast.LENGTH_LONG).show();
        } finally {
            db.close();
        }
    }



    private String categorizeTransaction(String description, String type) {
        if (description == null) return "Other";

        String desc = description.toLowerCase();

        // Income categories
        if (type.equals("income")) {
            if (desc.contains("salary") || desc.contains("wage") || desc.contains("payroll")) return "Salary";
            if (desc.contains("business") || desc.contains("sale") || desc.contains("payment")) return "Business";
            return "Income";
        }

        // Expense categories
        if (desc.contains("jumia") || desc.contains("shop") || desc.contains("store") || desc.contains("market")) return "Shopping";
        if (desc.contains("uber") || desc.contains("taxi") || desc.contains("matatu") || desc.contains("transport")) return "Transport";
        if (desc.contains("restaurant") || desc.contains("food") || desc.contains("cafe")) return "Food & Drink";
        if (desc.contains("rent") || desc.contains("house") || desc.contains("landlord")) return "Rent";
        if (desc.contains("sacco") || desc.contains("bank") || desc.contains("loan")) return "Other";

        return "Other";
    }


    private void displayTransactionSummary() {
        List<TransactionAdapter.Transaction> transactions = new ArrayList<>();
        double totalIncome = 0, totalExpenses = 0;

        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);

        // Query with all fields including category and source
        Cursor cursor = db.rawQuery("SELECT date, amount, type, description, category, source FROM Transactions ORDER BY date DESC", null);

        if (cursor.moveToFirst()) {
            transactionLayout.setVisibility(View.VISIBLE);
            emptyStateLayout.setVisibility(View.GONE);

            do {
                String date = cursor.getString(0);
                double amount = cursor.getDouble(1);
                String type = cursor.getString(2);
                String description = cursor.getString(3);
                String category = cursor.getString(4);
                String source = cursor.getString(5);

                // Handle null values
                if (description == null || description.isEmpty()) {
                    description = "M-Pesa Transaction";
                }
                if (category == null || category.isEmpty()) {
                    category = categorizeTransaction(description, type);
                }
                if (source == null || source.isEmpty()) {
                    source = "M-Pesa";
                }

                if (type.equals("income")) {
                    totalIncome += amount;
                } else if (type.equals("expense")) {
                    totalExpenses += amount;
                }

                transactions.add(new TransactionAdapter.Transaction(date, type, amount, description, category, source));
            } while (cursor.moveToNext());
        } else {
            transactionLayout.setVisibility(View.GONE);
            emptyStateLayout.setVisibility(View.VISIBLE);
        }

        cursor.close();
        db.close();

        // Format amounts in Kenyan Shilling format
        tvIncomeAmount.setText(String.format("Ksh %,.0f", totalIncome));
        tvExpenseAmount.setText(String.format("Ksh %,.0f", totalExpenses));

        adapter.updateTransactions(transactions);
    }

    private String getSavedProfileName() {
        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);
        String name = null;
        Cursor cursor = db.rawQuery("SELECT name FROM Profile ORDER BY id DESC LIMIT 1", null);
        if (cursor.moveToFirst()) {
            name = cursor.getString(0);
        }
        cursor.close();
        db.close();
        return name;
    }

    // Test data method (keep for testing)

    private void clearAllTestData() {
        SQLiteDatabase db = openOrCreateDatabase("KifedhaDB", MODE_PRIVATE, null);
        try {
            int deletedRows = db.delete("Transactions", null, null);
            Toast.makeText(this, "Cleared " + deletedRows + " transactions. Ready to read SMS!", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Error clearing data: " + e.getMessage(), Toast.LENGTH_LONG).show();
        } finally {
            db.close();
        }
    }

    private void readSMSAndRefresh() {
        if (hasSMSPermission()) {
            clearAllTestData(); // Clear test data first
            Toast.makeText(this, "Reading M-Pesa messages from SMS inbox...", Toast.LENGTH_SHORT).show();
            saveTransactionsFromSMS(); // Read actual SMS
            displayTransactionSummary(); // Refresh display
        } else {
            Toast.makeText(this, "SMS permission required to read M-Pesa messages", Toast.LENGTH_LONG).show();
            requestSMSPermission();
        }
    }


    private void setupBottomNavigation() {
        BottomNavigationView bottomNav = findViewById(R.id.bottom_navigation);

        // Set Home as selected by default
        bottomNav.setSelectedItemId(R.id.nav_home);

        bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                // Already on home, refresh data
                displayTransactionSummary();
                return true;

            } else if (itemId == R.id.nav_transactions) {
                // Navigate to transactions activity
                Intent intent = new Intent(HomeActivity.this, TransactionsActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_add) {
                // Navigate to add transaction activity
                Intent intent = new Intent(HomeActivity.this, AddTransactionActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_categories) {
                // Navigate to categories activity
                Intent intent = new Intent(HomeActivity.this, CategoriesActivity.class);
                startActivity(intent);
                return true;

            } else if (itemId == R.id.nav_settings) {
                // Navigate to settings activity
                Intent intent = new Intent(HomeActivity.this, SettingsActivity.class);
                startActivity(intent);
                return true;
            }

            return false;
        });
    }



    private String determineTransactionType(String smsBody, int patternIndex) {
        String body = smsBody.toLowerCase();

        // Income indicators (money coming in)
        if (body.contains("received") || body.contains("credited") ||
                body.contains("deposit") || body.contains("incoming transfer") ||
                body.contains("has been credited to") ||
                body.contains("you have received")) {
            return "income";
        }

        // Expense indicators (money going out)
        if (body.contains("sent") || body.contains("paid") || body.contains("withdrawn") ||
                body.contains("debited") || body.contains("purchase") || body.contains("outgoing transfer") ||
                body.contains("has been debited") || body.contains("till transfer") ||
                body.contains("payment of")) {
            return "expense";
        }

        // Fallback based on pattern index for your specific patterns
        switch (patternIndex) {
            case 0: // NCBA debit
            case 1: // NCBA Till transfer
                return "expense";
            case 2: // FamilyBank credit
            case 3: // FamilyBank payment received
            case 4: // FamilyBank received
                return "income";
            default:
                return "expense"; // Default assumption
        }
    }



    private boolean isFinancialMessage(String smsBody) {
        String body = smsBody.toLowerCase();

        // NCBA Bank patterns
        boolean isNcba = body.contains("ncba") &&
                (body.contains("debited") || body.contains("credited") || body.contains("mpesa till transfer")) &&
                (body.contains("kes") || body.contains("ksh"));

        // FamilyBank patterns
        boolean isFamilyBank = body.contains("familybank") ||
                (body.contains("confirmed") && body.contains("payment") && body.contains("received")) ||
                (body.contains("has been credited to") && body.contains("mpesa receipt"));

        // M-Pesa patterns (existing)
        boolean isMpesa = body.contains("confirmed") &&
                (body.contains("received") || body.contains("sent") || body.contains("paid") || body.contains("withdrawn")) &&
                (body.contains("ksh") || body.contains("kes")) &&
                body.contains("balance");

        // Other banks and services (keep existing logic)
        boolean isOtherBank = (body.contains("account") || body.contains("debit") || body.contains("credit") ||
                body.contains("transaction") || body.contains("transfer")) &&
                (body.contains("ksh") || body.contains("kes") || body.contains("balance"));

        return isNcba || isFamilyBank || isMpesa || isOtherBank;
    }

    // Enhanced regex patterns for multiple financial services
    private Pattern[] getFinancialServicePatterns() {
        return new Pattern[] {
                // NCBA BANK PATTERNS (from your screenshots)
                // Pattern 1: "Your account 448****016 has been debited with KES 60.00 on 13/09/2025 20:25"
                Pattern.compile("(?i)Your\\s+account\\s+\\d+\\*+\\d+\\s+has\\s+been\\s+debited\\s+with\\s+(?:KES|Ksh)\\.?\\s?([\\d,]+\\.?\\d*)\\s+on\\s+(\\d{1,2}/\\d{1,2}/\\d{4}\\s+\\d{2}:\\d{2})"),

                // Pattern 2: "Mpesa Till transfer of KES 60 to 8364468 JOHN MACHARIA NGUNJIRI"
                Pattern.compile("(?i)Mpesa\\s+Till\\s+transfer\\s+of\\s+(?:KES|Ksh)\\.?\\s?([\\d,]+\\.?\\d*)\\s+to\\s+(\\d+)\\s+([A-Z\\s]+?)\\s+BANK\\s+REF"),

                // FAMILYBANK PATTERNS (from your screenshots)
                // Pattern 3: "Dear JAMES MWANGI MUCHIRI: KES 80 has been credited to 254791179488 - lirah khahombi musindayi"
                Pattern.compile("(?i)Dear\\s+[A-Z\\s]+:\\s+(?:KES|Ksh)\\.?\\s?([\\d,]+\\.?\\d*)\\s+has\\s+been\\s+credited\\s+to\\s+(\\d+)\\s+-\\s+([A-Z\\s]+?)\\s+with\\s+Ref"),

                // Pattern 4: "Confirmed. Payment of Ksh. 20.00 to MERCY SHOP(2025096) has been received"
                Pattern.compile("(?i)Confirmed\\.\\s+Payment\\s+of\\s+(?:KES|Ksh)\\.?\\s?([\\d,]+\\.?\\d*)\\s+to\\s+([A-Z\\s]+?)\\([\\d]+\\)\\s+has\\s+been\\s+received.*?on\\s+(\\d{1,2}-\\d{1,2}-\\d{4}\\s+\\d{2}:\\d{2})"),

                // Pattern 5: "Confirmed. You have received KES 50.00 for Account 2251197 from JAMES MWANGI"
                Pattern.compile("(?i)Confirmed\\.\\s+You\\s+have\\s+received\\s+(?:KES|Ksh)\\.?\\s?([\\d,]+\\.?\\d*)\\s+for\\s+Account\\s+\\d+\\s+from\\s+([A-Z\\s]+?)\\s+\\d+.*?on\\s+(\\d{1,2}-\\d{1,2}-\\d{4}\\s+\\d{2}:\\d{2})"),

                // EQUITY BANK PATTERNS (enhanced)
                Pattern.compile("(?i)Confirmed\\.\\s+(?:KES|Ksh)\\.?\\s?([\\d,]+\\.?\\d*)\\s+from\\s+([A-Z\\s]+?)\\s+(\\d{10})\\s+received\\s+via\\s+M-Pesa.*?(\\d{2}-\\d{2}-\\d{4})"),
                Pattern.compile("(?i)Your\\s+transaction\\s+of\\s+(?:KES|Kshs)\\.?\\s?([\\d,]+\\.?\\d*)\\s+has\\s+been\\s+credited\\s+to\\s+(\\d{10})\\s+([A-Z\\s]+?).*?(\\d{2}/\\d{2}/\\d{4})"),

                // KCB BANK PATTERNS (enhanced)
                Pattern.compile("(?i)You\\s+have\\s+received\\s+(?:KES|Ksh)\\.?\\s?([\\d,]+\\.?\\d*)\\s+from\\s+([A-Z\\s]+?)\\s+(\\d{10}).*?on\\s+(\\d{1,2}/\\d{1,2}/\\d{2,4})"),
                Pattern.compile("(?i)You\\s+have\\s+sent\\s+(?:KES|Ksh)\\.?\\s?([\\d,]+\\.?\\d*)\\s+to\\s+([A-Z\\s]+?)\\s+(\\d{10}).*?on\\s+(\\d{1,2}/\\d{1,2}/\\d{2,4})"),

                // M-PESA PATTERNS (existing - keep these)
                Pattern.compile("(?i).*?received\\s+(?:Ksh|KES)\\.?\\s?([\\d,]+\\.?\\d*).*?from\\s+([A-Z\\s]+?)\\s+(\\d{10}).*?(\\d{1,2}/\\d{1,2}/\\d{2,4})"),
                Pattern.compile("(?i).*?(?:Ksh|KES)\\.?\\s?([\\d,]+\\.?\\d*)\\s+sent\\s+to\\s+([A-Z\\s]+?)\\s+(\\d{10}).*?(\\d{1,2}/\\d{1,2}/\\d{2,4})"),
                Pattern.compile("(?i).*?(?:Ksh|KES)\\.?\\s?([\\d,]+\\.?\\d*)\\s+paid\\s+to\\s+([A-Z\\s0-9]+?).*?(\\d{1,2}/\\d{1,2}/\\d{2,4})"),

                // AIRTEL MONEY PATTERNS
                Pattern.compile("(?i).*?airtel\\s+money.*?received\\s+(?:Ksh|KES)\\.?\\s?([\\d,]+\\.?\\d*).*?from\\s+([A-Z\\s]+?)\\s+(\\d{10}).*?(\\d{1,2}/\\d{1,2}/\\d{2,4})"),
                Pattern.compile("(?i).*?airtel\\s+money.*?sent\\s+(?:Ksh|KES)\\.?\\s?([\\d,]+\\.?\\d*).*?to\\s+([A-Z\\s]+?)\\s+(\\d{10}).*?(\\d{1,2}/\\d{1,2}/\\d{2,4})"),

                // GENERIC FALLBACK PATTERNS
                Pattern.compile("(?i).*?credited.*?(?:Ksh|KES)\\.?\\s?([\\d,]+\\.?\\d*).*?from\\s+([A-Z\\s]+?).*?(\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4})"),
                Pattern.compile("(?i).*?debited.*?(?:Ksh|KES)\\.?\\s?([\\d,]+\\.?\\d*).*?to\\s+([A-Z\\s0-9]+?).*?(\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4})")
        };
    }


    // Enhanced source determination based on your screenshots
    private String determineTransactionSource(String smsBody, String senderAddress) {
        String body = smsBody.toLowerCase();
        String address = senderAddress.toUpperCase();

        // Based on your screenshots
        if (address.contains("NCBA") || body.contains("ncba")) {
            return "NCBA Bank";
        } else if (address.contains("FAMILYBANK") || body.contains("familybank")) {
            return "FamilyBank";
        } else if (body.contains("mpesa") || body.contains("m-pesa") || address.contains("MPESA") || address.contains("SAFARICOM")) {
            return "M-Pesa";
        } else if (body.contains("airtel money") || body.contains("airtelmoney") || address.contains("AIRTEL")) {
            return "Airtel Money";
        } else if (body.contains("t-kash") || body.contains("tkash") || address.contains("TELKOM")) {
            return "T-Kash";
        } else if (body.contains("equity") || address.contains("EQUITY")) {
            return "Equity Bank";
        } else if (body.contains("kcb") || address.contains("KCB")) {
            return "KCB Bank";
        } else if (body.contains("co-op") || address.contains("COOP")) {
            return "Co-op Bank";
        } else if (body.contains("dtb") || address.contains("DTB")) {
            return "DTB Bank";
        } else if (body.contains("absa") || address.contains("ABSA")) {
            return "Absa Bank";
        } else if (body.contains("stanbic") || address.contains("STANBIC")) {
            return "Stanbic Bank";
        } else {
            return "Financial Service";
        }
    }

    // Enhanced categorization for different transaction types
    private String categorizeTransaction(String description, String type, String source) {
        if (description == null) return "Other";

        String desc = description.toLowerCase();

        // Income categories
        if (type.equals("income")) {
            if (desc.contains("salary") || desc.contains("wage") || desc.contains("payroll")) return "Salary";
            if (desc.contains("business") || desc.contains("sale") || desc.contains("payment")) return "Business";
            if (desc.contains("transfer") || desc.contains("sent")) return "Transfer In";
            return "Income";
        }

        // Expense categories based on source and description
        if (desc.contains("jumia") || desc.contains("shop") || desc.contains("store") || desc.contains("market") ||
                desc.contains("supermarket") || desc.contains("mall")) return "Shopping";
        if (desc.contains("uber") || desc.contains("taxi") || desc.contains("matatu") || desc.contains("transport") ||
                desc.contains("fuel") || desc.contains("petrol")) return "Transport";
        if (desc.contains("restaurant") || desc.contains("food") || desc.contains("cafe") || desc.contains("hotel")) return "Food & Drink";
        if (desc.contains("rent") || desc.contains("house") || desc.contains("landlord") || desc.contains("utilities")) return "Housing";
        if (desc.contains("sacco") || desc.contains("loan") || desc.contains("insurance")) return "Financial Services";
        if (desc.contains("school") || desc.contains("university") || desc.contains("education")) return "Education";
        if (desc.contains("hospital") || desc.contains("clinic") || desc.contains("medical") || desc.contains("pharmacy")) return "Healthcare";
        if (desc.contains("airtime") || desc.contains("data") || desc.contains("bundles")) return "Communication";
        if (desc.contains("atm") || desc.contains("withdrawal") || desc.contains("cash")) return "Cash Withdrawal";
        if (desc.contains("transfer") || desc.contains("sent")) return "Transfer Out";

        return "Other";
    }

    // Enhanced method to parse transactions with improved group handling
    private boolean parseTransaction(String body, String address, Pattern[] patterns, SQLiteDatabase db) {
        for (int i = 0; i < patterns.length; i++) {
            Matcher matcher = patterns[i].matcher(body);
            if (matcher.find()) {
                try {
                    // Extract amount (always in group 1)
                    String amountStr = matcher.group(1).replace(",", "");
                    double amount = Double.parseDouble(amountStr);

                    String description = "Transaction";
                    String dateStr = "";
                    String transactionType = "expense"; // Default

                    // Handle different pattern structures based on pattern index
                    switch (i) {
                        case 0: // NCBA debit pattern
                            description = "NCBA Debit";
                            dateStr = formatDateTime(matcher.group(2)); // "13/09/2025 20:25"
                            transactionType = "expense";
                            break;

                        case 1: // NCBA Till transfer pattern
                            description = matcher.group(3).trim(); // "JOHN MACHARIA NGUNJIRI"
                            dateStr = getCurrentDate(); // Use current date as SMS doesn't have date
                            transactionType = "expense";
                            break;

                        case 2: // FamilyBank credit pattern
                            description = "From " + matcher.group(3).trim(); // "lirah khahombi musindayi"
                            dateStr = getCurrentDate();
                            transactionType = "income";
                            break;

                        case 3: // FamilyBank payment received pattern
                            description = matcher.group(2).trim(); // "MERCY SHOP"
                            dateStr = formatDateTime(matcher.group(3)); // "23-09-2025 20:10"
                            transactionType = "income";
                            break;

                        case 4: // FamilyBank received pattern
                            description = "From " + matcher.group(2).trim(); // "JAMES MWANGI"
                            dateStr = formatDateTime(matcher.group(3)); // "27-09-2025 08:45"
                            transactionType = "income";
                            break;

                        default:
                            // Handle other patterns generically
                            if (matcher.groupCount() >= 2) {
                                String possibleDesc = matcher.group(2);
                                if (possibleDesc != null && !possibleDesc.matches("\\d+")) {
                                    description = possibleDesc.trim();
                                }
                            }

                            // Find date in the last group that looks like a date
                            for (int j = matcher.groupCount(); j >= 1; j--) {
                                String groupValue = matcher.group(j);
                                if (groupValue != null && groupValue.matches("\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4}.*")) {
                                    dateStr = formatDateTime(groupValue);
                                    break;
                                }
                            }

                            // Determine transaction type from SMS content
                            transactionType = determineTransactionType(body, i);
                            break;
                    }

                    // Fallback to current date if no date found
                    if (dateStr.isEmpty()) {
                        dateStr = getCurrentDate();
                    }

                    // Determine source
                    String transactionSource = determineTransactionSource(body, address);

                    // Check if transaction already exists
                    Cursor checkCursor = db.rawQuery(
                            "SELECT id FROM Transactions WHERE date = ? AND amount = ? AND type = ? AND description = ? AND source = ?",
                            new String[]{dateStr, String.valueOf(amount), transactionType, description, transactionSource}
                    );

                    if (!checkCursor.moveToFirst()) {
                        String category = categorizeTransaction(description, transactionType, transactionSource);

                        db.execSQL(
                                "INSERT INTO Transactions (date, amount, type, description, category, source, raw_sms, phone_number) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                                new String[]{dateStr, String.valueOf(amount), transactionType, description, category, transactionSource, body, address}
                        );

                        android.util.Log.d("SMS_PARSED", "Added: " + transactionType + " " + amount + " - " + description + " via " + transactionSource);
                        checkCursor.close();
                        return true; // Successfully parsed
                    }
                    checkCursor.close();

                } catch (Exception e) {
                    android.util.Log.e("SMS_PARSE_ERROR", "Error parsing SMS: " + e.getMessage());
                    continue;
                }
            }
        }
        return false; // No pattern matched
    }



    // Enhanced date/time formatting
    private String formatDateTime(String dateTimeStr) {
        try {
            // Handle different formats from your SMS examples
            dateTimeStr = dateTimeStr.trim();

            // Format: "13/09/2025 20:25" or "23-09-2025 20:10Hrs"
            if (dateTimeStr.contains("Hrs")) {
                dateTimeStr = dateTimeStr.replace("Hrs", "").trim();
            }

            // Convert to standard date format
            String[] parts;
            if (dateTimeStr.contains("/")) {
                parts = dateTimeStr.split("/");
            } else if (dateTimeStr.contains("-")) {
                parts = dateTimeStr.split("-");
            } else {
                return getCurrentDate();
            }

            if (parts.length >= 3) {
                String day = parts[0].length() == 1 ? "0" + parts[0] : parts[0];
                String month = parts[1].length() == 1 ? "0" + parts[1] : parts[1];
                String year = parts[2].split(" ")[0]; // Remove time part if present

                return year + "-" + month + "-" + day;
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
        return getCurrentDate();
    }

    @SuppressLint("NewApi")
    private String getCurrentDate() {
        return java.time.LocalDate.now().toString();
    }




}