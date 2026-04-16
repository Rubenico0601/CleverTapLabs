package com.example.clevertaplab;

import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * PromosApiService handles CleverTap Promos API calls.
 *
 * Supports:
 * - Wallet: Credit/Debit points, Get balance
 * - Coupons: Fetch, Validate, Redeem
 *
 * Documentation: https://developer.clevertap.com/docs/promo-apis
 */
public class PromosApiService {

    private static final String TAG = "CT_PROMOS_API";

    // Region-specific base URLs
    // Change based on your CleverTap account region: in1, us1, eu1, sg1, etc.
    private static final String BASE_URL = "https://eu1.api.clevertap.com/1/promo";

    // API Credentials - Replace with your actual credentials
    // For production, store these securely (not hardcoded)
    private String accountId;
    private String passcode;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface ApiCallback<T> {
        void onSuccess(T result);
        void onError(String error);
    }

    public PromosApiService(String accountId, String passcode) {
        this.accountId = accountId;
        this.passcode = passcode;
    }

    // ==================== WALLET APIs ====================

    /**
     * Credit or Debit points to/from user wallet
     *
     * @param identity User identifier
     * @param walletId Wallet ID
     * @param points Number of points (positive)
     * @param transactionType "CREDIT" or "DEBIT"
     * @param description Transaction description
     * @param callback Response callback
     */
    public void creditDebitWallet(String identity, String walletId, int points,
                                   String transactionType, String description,
                                   ApiCallback<JSONObject> callback) {
        executor.execute(() -> {
            try {
                String endpoint = BASE_URL + "/creditDebit?identity=" + identity + "&walletId=" + walletId;

                JSONObject body = new JSONObject();
                body.put("points", points);
                body.put("transactionType", transactionType);
                body.put("description", description);

                JSONObject response = makePostRequest(endpoint, body);
                mainHandler.post(() -> callback.onSuccess(response));

            } catch (Exception e) {
                Log.e(TAG, "creditDebitWallet error: " + e.getMessage());
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Get wallet details including balance
     *
     * @param identity User identifier
     * @param callback Response callback
     */
    public void getWalletDetails(String identity, ApiCallback<JSONObject> callback) {
        executor.execute(() -> {
            try {
                String endpoint = BASE_URL + "/wallet?identity=" + identity;
                JSONObject response = makeGetRequest(endpoint);
                mainHandler.post(() -> callback.onSuccess(response));

            } catch (Exception e) {
                Log.e(TAG, "getWalletDetails error: " + e.getMessage());
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Get wallet transaction history
     *
     * @param identity User identifier
     * @param walletId Wallet ID
     * @param callback Response callback
     */
    public void getWalletTransactions(String identity, String walletId, ApiCallback<JSONObject> callback) {
        executor.execute(() -> {
            try {
                String endpoint = BASE_URL + "/wallet/transactions?identity=" + identity + "&walletId=" + walletId;
                JSONObject response = makeGetRequest(endpoint);
                mainHandler.post(() -> callback.onSuccess(response));

            } catch (Exception e) {
                Log.e(TAG, "getWalletTransactions error: " + e.getMessage());
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    // ==================== COUPON APIs ====================

    /**
     * Fetch available coupons for a user
     *
     * @param identity User identifier (optional)
     * @param callback Response callback
     */
    public void fetchCoupons(String identity, ApiCallback<JSONObject> callback) {
        executor.execute(() -> {
            try {
                String endpoint = BASE_URL + "/coupons";
                if (identity != null && !identity.isEmpty()) {
                    endpoint += "?identity=" + identity;
                }

                JSONObject body = new JSONObject();
                JSONObject order = new JSONObject();
                order.put("orderId", "test_order_" + System.currentTimeMillis());
                order.put("saleAmount", 100);
                body.put("order", order);

                JSONObject response = makePostRequest(endpoint, body);
                mainHandler.post(() -> callback.onSuccess(response));

            } catch (Exception e) {
                Log.e(TAG, "fetchCoupons error: " + e.getMessage());
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Validate a coupon code
     *
     * @param identity User identifier
     * @param couponCode Coupon code to validate
     * @param saleAmount Order amount
     * @param callback Response callback
     */
    public void validateCoupon(String identity, String couponCode, double saleAmount,
                               ApiCallback<JSONObject> callback) {
        executor.execute(() -> {
            try {
                String endpoint = BASE_URL + "/coupons/validate";
                if (identity != null && !identity.isEmpty()) {
                    endpoint += "?identity=" + identity;
                }

                JSONObject body = new JSONObject();
                body.put("couponCode", couponCode);

                JSONObject order = new JSONObject();
                order.put("orderId", "order_" + System.currentTimeMillis());
                order.put("saleAmount", saleAmount);
                order.put("saleMrpTotal", saleAmount);
                order.put("saleChannel", "mobile_app");
                body.put("order", order);

                JSONObject response = makePostRequest(endpoint, body);
                mainHandler.post(() -> callback.onSuccess(response));

            } catch (Exception e) {
                Log.e(TAG, "validateCoupon error: " + e.getMessage());
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    /**
     * Redeem a coupon
     *
     * @param identity User identifier
     * @param couponCode Coupon code to redeem
     * @param orderId Order ID
     * @param saleAmount Order amount
     * @param callback Response callback
     */
    public void redeemCoupon(String identity, String couponCode, String orderId,
                             double saleAmount, ApiCallback<JSONObject> callback) {
        executor.execute(() -> {
            try {
                String endpoint = BASE_URL + "/coupons/apply";
                if (identity != null && !identity.isEmpty()) {
                    endpoint += "?identity=" + identity;
                }

                JSONObject body = new JSONObject();
                body.put("couponCode", couponCode);
                body.put("action", "REDEEM");

                JSONObject order = new JSONObject();
                order.put("orderId", orderId);
                order.put("saleAmount", saleAmount);
                body.put("order", order);

                JSONObject response = makePostRequest(endpoint, body);
                mainHandler.post(() -> callback.onSuccess(response));

            } catch (Exception e) {
                Log.e(TAG, "redeemCoupon error: " + e.getMessage());
                mainHandler.post(() -> callback.onError(e.getMessage()));
            }
        });
    }

    // ==================== HTTP HELPERS ====================

    private JSONObject makePostRequest(String endpoint, JSONObject body) throws IOException, JSONException {
        URL url = new URL(endpoint);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        try {
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("X-CleverTap-Account-Id", accountId);
            conn.setRequestProperty("X-CleverTap-Passcode", passcode);
            conn.setDoOutput(true);
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(30000);

            Log.d(TAG, "POST Request to: " + endpoint);
            Log.d(TAG, "Request Body: " + body.toString());

            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = body.toString().getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }

            int responseCode = conn.getResponseCode();
            Log.d(TAG, "Response Code: " + responseCode);

            BufferedReader reader;
            if (responseCode >= 200 && responseCode < 300) {
                reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            } else {
                reader = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
            }

            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            Log.d(TAG, "Response: " + response.toString());
            return new JSONObject(response.toString());

        } finally {
            conn.disconnect();
        }
    }

    private JSONObject makeGetRequest(String endpoint) throws IOException, JSONException {
        URL url = new URL(endpoint);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        try {
            conn.setRequestMethod("GET");
            conn.setRequestProperty("X-CleverTap-Account-Id", accountId);
            conn.setRequestProperty("X-CleverTap-Passcode", passcode);
            conn.setConnectTimeout(30000);
            conn.setReadTimeout(30000);

            Log.d(TAG, "GET Request to: " + endpoint);

            int responseCode = conn.getResponseCode();
            Log.d(TAG, "Response Code: " + responseCode);

            BufferedReader reader;
            if (responseCode >= 200 && responseCode < 300) {
                reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            } else {
                reader = new BufferedReader(new InputStreamReader(conn.getErrorStream()));
            }

            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();

            Log.d(TAG, "Response: " + response.toString());
            return new JSONObject(response.toString());

        } finally {
            conn.disconnect();
        }
    }

    // ==================== HELPER METHODS ====================

    /**
     * Parse wallet balance from API response
     */
    public static double parseWalletBalance(JSONObject response) {
        try {
            if (response.has("record")) {
                JSONObject record = response.getJSONObject("record");
                if (record.has("activePoints")) {
                    return record.getDouble("activePoints");
                }
            }
            if (response.has("activePoints")) {
                return response.getDouble("activePoints");
            }
        } catch (JSONException e) {
            Log.e(TAG, "Error parsing wallet balance: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Parse coupons array from API response
     */
    public static JSONArray parseCoupons(JSONObject response) {
        try {
            if (response.has("records")) {
                return response.getJSONArray("records");
            }
        } catch (JSONException e) {
            Log.e(TAG, "Error parsing coupons: " + e.getMessage());
        }
        return new JSONArray();
    }
}
