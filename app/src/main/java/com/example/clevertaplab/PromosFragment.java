package com.example.clevertaplab;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * PromosFragment demonstrates CleverTap Promos API functionality.
 *
 * Features:
 * - Wallet: Credit/Debit points, View balance
 * - Coupons: Fetch available coupons, Validate coupon codes
 *
 * Documentation: https://developer.clevertap.com/docs/promo-apis
 */
public class PromosFragment extends Fragment {

    private static final String TAG = "CT_PROMOS";

    // API Configuration
    private TextInputEditText etAccountId;
    private TextInputEditText etPasscode;
    private TextInputEditText etIdentity;
    private TextInputEditText etWalletId;

    // Wallet
    private TextInputEditText etPoints;
    private TextInputEditText etDescription;
    private TextView tvWalletBalance;
    private MaterialButton btnCredit;
    private MaterialButton btnDebit;
    private MaterialButton btnGetWallet;

    // Coupons
    private TextInputEditText etCouponCode;
    private TextInputEditText etOrderAmount;
    private MaterialButton btnFetchCoupons;
    private MaterialButton btnValidateCoupon;

    // Response
    private TextView tvApiResponse;
    private MaterialButton btnClearResponse;
    private FrameLayout loadingOverlay;

    private PromosApiService apiService;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_promos, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initViews(view);
        setupClickListeners();

        Log.d(TAG, "PromosFragment initialized");
    }

    private void initViews(View view) {
        // API Configuration
        etAccountId = view.findViewById(R.id.etAccountId);
        etPasscode = view.findViewById(R.id.etPasscode);
        etIdentity = view.findViewById(R.id.etIdentity);
        etWalletId = view.findViewById(R.id.etWalletId);

        // Wallet
        etPoints = view.findViewById(R.id.etPoints);
        etDescription = view.findViewById(R.id.etDescription);
        tvWalletBalance = view.findViewById(R.id.tvWalletBalance);
        btnCredit = view.findViewById(R.id.btnCredit);
        btnDebit = view.findViewById(R.id.btnDebit);
        btnGetWallet = view.findViewById(R.id.btnGetWallet);

        // Coupons
        etCouponCode = view.findViewById(R.id.etCouponCode);
        etOrderAmount = view.findViewById(R.id.etOrderAmount);
        btnFetchCoupons = view.findViewById(R.id.btnFetchCoupons);
        btnValidateCoupon = view.findViewById(R.id.btnValidateCoupon);

        // Response
        tvApiResponse = view.findViewById(R.id.tvApiResponse);
        btnClearResponse = view.findViewById(R.id.btnClearResponse);
        loadingOverlay = view.findViewById(R.id.loadingOverlay);
    }

    private void setupClickListeners() {
        // Wallet actions
        btnCredit.setOnClickListener(v -> creditWallet());
        btnDebit.setOnClickListener(v -> debitWallet());
        btnGetWallet.setOnClickListener(v -> getWalletDetails());

        // Coupon actions
        btnFetchCoupons.setOnClickListener(v -> fetchCoupons());
        btnValidateCoupon.setOnClickListener(v -> validateCoupon());

        // Clear response
        btnClearResponse.setOnClickListener(v -> {
            tvApiResponse.setText("API responses will appear here...");
        });
    }

    private PromosApiService getApiService() {
        String accountId = getText(etAccountId);
        String passcode = getText(etPasscode);

        if (accountId.isEmpty() || passcode.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter Account ID and Passcode", Toast.LENGTH_SHORT).show();
            return null;
        }

        return new PromosApiService(accountId, passcode);
    }

    // ==================== WALLET OPERATIONS ====================

    private void creditWallet() {
        PromosApiService service = getApiService();
        if (service == null) return;

        String identity = getText(etIdentity);
        String walletId = getText(etWalletId);
        String pointsStr = getText(etPoints);
        String description = getText(etDescription);

        if (identity.isEmpty() || walletId.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter Identity and Wallet ID", Toast.LENGTH_SHORT).show();
            return;
        }

        int points;
        try {
            points = Integer.parseInt(pointsStr);
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), "Invalid points value", Toast.LENGTH_SHORT).show();
            return;
        }

        showLoading(true);
        service.creditDebitWallet(identity, walletId, points, "CREDIT", description,
                new PromosApiService.ApiCallback<JSONObject>() {
                    @Override
                    public void onSuccess(JSONObject result) {
                        showLoading(false);
                        displayResponse("CREDIT WALLET", result);
                        updateWalletBalance(result);
                        Toast.makeText(requireContext(), "Points credited successfully!", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String error) {
                        showLoading(false);
                        displayError("CREDIT WALLET", error);
                    }
                });
    }

    private void debitWallet() {
        PromosApiService service = getApiService();
        if (service == null) return;

        String identity = getText(etIdentity);
        String walletId = getText(etWalletId);
        String pointsStr = getText(etPoints);
        String description = getText(etDescription);

        if (identity.isEmpty() || walletId.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter Identity and Wallet ID", Toast.LENGTH_SHORT).show();
            return;
        }

        int points;
        try {
            points = Integer.parseInt(pointsStr);
        } catch (NumberFormatException e) {
            Toast.makeText(requireContext(), "Invalid points value", Toast.LENGTH_SHORT).show();
            return;
        }

        showLoading(true);
        service.creditDebitWallet(identity, walletId, points, "DEBIT", description,
                new PromosApiService.ApiCallback<JSONObject>() {
                    @Override
                    public void onSuccess(JSONObject result) {
                        showLoading(false);
                        displayResponse("DEBIT WALLET", result);
                        updateWalletBalance(result);
                        Toast.makeText(requireContext(), "Points debited successfully!", Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onError(String error) {
                        showLoading(false);
                        displayError("DEBIT WALLET", error);
                    }
                });
    }

    private void getWalletDetails() {
        PromosApiService service = getApiService();
        if (service == null) return;

        String identity = getText(etIdentity);

        if (identity.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter Identity", Toast.LENGTH_SHORT).show();
            return;
        }

        showLoading(true);
        service.getWalletDetails(identity, new PromosApiService.ApiCallback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject result) {
                showLoading(false);
                displayResponse("GET WALLET DETAILS", result);
                updateWalletBalanceFromDetails(result);
            }

            @Override
            public void onError(String error) {
                showLoading(false);
                displayError("GET WALLET DETAILS", error);
            }
        });
    }

    private void updateWalletBalance(JSONObject response) {
        double balance = PromosApiService.parseWalletBalance(response);
        tvWalletBalance.setText(String.format("Balance: %.2f pts", balance));
    }

    private void updateWalletBalanceFromDetails(JSONObject response) {
        try {
            if (response.has("record")) {
                JSONObject record = response.getJSONObject("record");
                if (record.has("activePoints")) {
                    double balance = record.getDouble("activePoints");
                    tvWalletBalance.setText(String.format("Balance: %.2f pts", balance));
                    return;
                }
            }
            // Try alternate response structure
            if (response.has("activePoints")) {
                double balance = response.getDouble("activePoints");
                tvWalletBalance.setText(String.format("Balance: %.2f pts", balance));
            }
        } catch (JSONException e) {
            Log.e(TAG, "Error parsing wallet details: " + e.getMessage());
        }
    }

    // ==================== COUPON OPERATIONS ====================

    private void fetchCoupons() {
        PromosApiService service = getApiService();
        if (service == null) return;

        String identity = getText(etIdentity);

        showLoading(true);
        service.fetchCoupons(identity, new PromosApiService.ApiCallback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject result) {
                showLoading(false);
                displayResponse("FETCH COUPONS", result);
                displayCouponsSummary(result);
            }

            @Override
            public void onError(String error) {
                showLoading(false);
                displayError("FETCH COUPONS", error);
            }
        });
    }

    private void validateCoupon() {
        PromosApiService service = getApiService();
        if (service == null) return;

        String identity = getText(etIdentity);
        String couponCode = getText(etCouponCode);
        String amountStr = getText(etOrderAmount);

        if (couponCode.isEmpty()) {
            Toast.makeText(requireContext(), "Please enter a coupon code", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            amount = 100;
        }

        showLoading(true);
        service.validateCoupon(identity, couponCode, amount, new PromosApiService.ApiCallback<JSONObject>() {
            @Override
            public void onSuccess(JSONObject result) {
                showLoading(false);
                displayResponse("VALIDATE COUPON", result);
                displayValidationResult(result);
            }

            @Override
            public void onError(String error) {
                showLoading(false);
                displayError("VALIDATE COUPON", error);
            }
        });
    }

    private void displayCouponsSummary(JSONObject response) {
        try {
            JSONArray coupons = PromosApiService.parseCoupons(response);
            int count = coupons.length();

            if (count > 0) {
                Toast.makeText(requireContext(), "Found " + count + " coupon(s)", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), "No coupons available", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error displaying coupons: " + e.getMessage());
        }
    }

    private void displayValidationResult(JSONObject response) {
        try {
            if (response.has("records")) {
                JSONArray records = response.getJSONArray("records");
                if (records.length() > 0) {
                    JSONObject coupon = records.getJSONObject(0);
                    boolean isApplicable = coupon.optBoolean("isApplicable", false);
                    String message = coupon.optString("message", "");

                    if (isApplicable) {
                        JSONObject savings = coupon.optJSONObject("couponSavings");
                        double discount = savings != null ? savings.optDouble("orderDiscount", 0) : 0;
                        Toast.makeText(requireContext(),
                                "Coupon valid! Discount: " + discount, Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(requireContext(),
                                "Coupon not applicable: " + message, Toast.LENGTH_LONG).show();
                    }
                    return;
                }
            }
            Toast.makeText(requireContext(), "Validation result received", Toast.LENGTH_SHORT).show();
        } catch (JSONException e) {
            Log.e(TAG, "Error parsing validation result: " + e.getMessage());
        }
    }

    // ==================== UI HELPERS ====================

    private void showLoading(boolean show) {
        if (loadingOverlay != null) {
            loadingOverlay.setVisibility(show ? View.VISIBLE : View.GONE);
        }
    }

    private void displayResponse(String operation, JSONObject response) {
        try {
            String formatted = "=== " + operation + " ===\n\n" +
                    response.toString(2) + "\n\n" +
                    "-------------------\n" +
                    tvApiResponse.getText();
            tvApiResponse.setText(formatted);
        } catch (JSONException e) {
            tvApiResponse.setText("=== " + operation + " ===\n" + response.toString());
        }
    }

    private void displayError(String operation, String error) {
        String formatted = "=== " + operation + " [ERROR] ===\n\n" +
                error + "\n\n" +
                "-------------------\n" +
                tvApiResponse.getText();
        tvApiResponse.setText(formatted);
        Toast.makeText(requireContext(), "Error: " + error, Toast.LENGTH_SHORT).show();
    }

    private String getText(TextInputEditText editText) {
        return editText != null && editText.getText() != null
                ? editText.getText().toString().trim()
                : "";
    }
}
