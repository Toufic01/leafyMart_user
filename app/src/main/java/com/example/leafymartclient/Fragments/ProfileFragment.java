package com.example.leafymartclient.Fragments;

import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.NetworkResponse;
import com.android.volley.ParseError;
import com.android.volley.Request;
import com.android.volley.Response;
import com.android.volley.toolbox.HttpHeaderParser;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import com.example.leafymartclient.Adapter.OrderAdapter;
import com.example.leafymartclient.Manager.SessionManager;
import com.example.leafymartclient.Model.OrderModel;
import com.example.leafymartclient.R;
import com.example.leafymartclient.Structure.ApiConfig;
import com.squareup.picasso.Picasso;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class ProfileFragment extends Fragment {

    private TextView profileName, profileEmail;
    private ImageView profileImage;
    private RecyclerView orderRecyclerView;
    private List<OrderModel> orderList;
    private OrderAdapter orderAdapter;

    private static final long POLL_INTERVAL = 5000; //  5seconds
    private Handler handler = new Handler();
    private Runnable ordersChecker;
    private int userId;
    private long lastUpdateTime = 0;


    // TODO: Replace with real logged-in user ID or pass it as argument

    public ProfileFragment() {
        // Required empty public constructor
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        profileName = view.findViewById(R.id.profile_name);
        profileEmail = view.findViewById(R.id.profile_email);
        profileImage = view.findViewById(R.id.profile_image);
        orderRecyclerView = view.findViewById(R.id.orderRecyclerView);

        orderList = new ArrayList<>();
        orderAdapter = new OrderAdapter(orderList, getContext());
        orderRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        orderRecyclerView.setAdapter(orderAdapter);

        // Get user ID from session manager
         userId = SessionManager.getInstance(requireContext()).getUserId();
        fetchProfileData(userId);

        return view;
    }

    private void fetchProfileData(int userId) {
        String url = ApiConfig.BASE_URL+ "/profile/" + userId;

        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    try {
                        boolean success = response.getBoolean("success");
                        if (success) {
                            JSONObject user = response.getJSONObject("user");
                            String name = user.getString("name");
                            String email = user.getString("email");
                            String profileImageUrl = user.getString("profile_image_url");

                            profileName.setText(name);
                            profileEmail.setText(email);

                            Picasso.get()
                                    .load(profileImageUrl)
                                    .placeholder(R.drawable.add_face)
                                    .error(R.drawable.baseline_star_16)
                                    .into(profileImage);


                            fetchOrders(userId);

                        } else {
                            profileName.setText("User not found");
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                },
                error -> {
                    error.printStackTrace();
                    profileName.setText("Error loading profile");
                });

        Volley.newRequestQueue(requireContext()).add(request);
    }
    private void fetchOrders(int userId) {
        String url = ApiConfig.BASE_URL + "/orders/user/" + userId;

        Log.d("ProfileFragment", "Fetching orders from: " + url);

        JsonObjectRequest req = new JsonObjectRequest(
                Request.Method.GET, url, null,
                response -> {
                    try {
                        Log.d("ProfileFragment", "API Response: " + response.toString());

                        // Handle error responses
                        if (response.has("error")) {
                            showError(response.getString("error"));
                            return;
                        }

                        List<OrderModel> newOrders = new ArrayList<>();

                        if (response.has("orders")) {
                            JSONArray ordersArray = response.getJSONArray("orders");
                            Log.d("ProfileFragment", "Found " + ordersArray.length() + " orders");

                            for (int i = 0; i < ordersArray.length(); i++) {
                                JSONObject o = ordersArray.getJSONObject(i);

                                // Use the correct field names that match your Flask API
                                int orderId = o.getInt("id"); // Flask returns "id", not "order_id"
                                String orderDate = o.getString("created_at"); // Flask returns "created_at", not "order_date"
                                String status = o.getString("status");

                                Log.d("ProfileFragment", "Order: id=" + orderId + ", date=" + orderDate + ", status=" + status);

                                newOrders.add(new OrderModel(
                                        orderId,
                                        orderDate,
                                        status
                                ));
                            }
                        }

                        updateOrderList(newOrders);

                    } catch (JSONException e) {
                        Log.e("ProfileFragment", "Order parse error", e);
                        showError("Error parsing order data: " + e.getMessage());
                    }
                },
                error -> {
                    Log.e("ProfileFragment", "Order fetch error: " + error.getMessage());
                    if (error.networkResponse != null) {
                        String errorData = new String(error.networkResponse.data);
                        Log.e("ProfileFragment", "Error response: " + errorData);
                    }
                    showError("Network error, retrying...");
                    handler.postDelayed(() -> fetchOrders(userId), POLL_INTERVAL);
                }
        );

        req.setRetryPolicy(new DefaultRetryPolicy(
                10000,
                DefaultRetryPolicy.DEFAULT_MAX_RETRIES,
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT));

        Volley.newRequestQueue(requireContext()).add(req);
    }

    private List<OrderModel> parseOrders(JSONArray ordersArray) throws JSONException {
        List<OrderModel> orders = new ArrayList<>();
        for (int i = 0; i < ordersArray.length(); i++) {
            JSONObject o = ordersArray.getJSONObject(i);
            orders.add(new OrderModel(
                    o.getInt("order_id"),
                    o.getString("order_date"),
                    o.getString("status")
            ));
        }
        return orders;
    }

    private boolean hasShownEmptyToast = false;

    private void updateOrderList(List<OrderModel> newOrders) {
        if (newOrders.isEmpty()) {
            if (!hasShownEmptyToast) {
                if (orderList.isEmpty()) {
                    Toast.makeText(getContext(), "order list empty", Toast.LENGTH_SHORT).show();
                    hasShownEmptyToast = true;  // mark toast shown
                }
            }
            orderList.clear();
            orderAdapter.notifyDataSetChanged();
            return;
        }



        // Update existing orders
        for (OrderModel newOrder : newOrders) {
            boolean found = false;
            for (int i = 0; i < orderList.size(); i++) {
                OrderModel existing = orderList.get(i);
                if (existing.getOrderId() == newOrder.getOrderId()) {
                    if (!existing.getStatus().equals(newOrder.getStatus())) {
                        // Status changed - update
                        orderList.set(i, newOrder);
                        orderAdapter.notifyItemChanged(i);
                    }
                    found = true;
                    break;
                }
            }

            if (!found) {
                // New order - add
                orderList.add(newOrder);
                orderAdapter.notifyItemInserted(orderList.size() - 1);
            }
        }

        // Remove deleted orders
        for (int i = orderList.size() - 1; i >= 0; i--) {
            boolean exists = false;
            for (OrderModel newOrder : newOrders) {
                if (orderList.get(i).getOrderId() == newOrder.getOrderId()) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                orderList.remove(i);
                orderAdapter.notifyItemRemoved(i);
            }
        }
    }



    private void showError(String message) {
        Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onResume() {
        super.onResume();
        lastUpdateTime = 0;
        startOrdersPolling();
    }

    @Override
    public void onPause() {
        super.onPause();
        stopOrdersPolling();
    }

    private void startOrdersPolling() {
        // Clear any existing callbacks
        stopOrdersPolling();

        // Initial fetch
        fetchOrders(userId);

        // Schedule periodic updates
        ordersChecker = new Runnable() {
            @Override
            public void run() {
                fetchOrders(userId);
                handler.postDelayed(this, POLL_INTERVAL);
            }
        };
        handler.postDelayed(ordersChecker, POLL_INTERVAL);
    }

    private void stopOrdersPolling() {
        handler.removeCallbacksAndMessages(null); // Clear all callbacks
    }

}
