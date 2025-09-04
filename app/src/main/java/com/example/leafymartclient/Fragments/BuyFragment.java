package com.example.leafymartclient.Fragments;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.example.leafymartclient.Activities.BkashPaymentActivity;
import com.example.leafymartclient.Adapter.BuyAdapter;
import com.example.leafymartclient.Manager.SessionManager;
import com.example.leafymartclient.Model.PlantModel;
import com.example.leafymartclient.R;
import com.example.leafymartclient.Structure.ApiConfig;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class BuyFragment extends Fragment implements BuyAdapter.OnQuantityChangeListener {

    private static final String ARG_SINGLE_PRODUCT = "singleProduct";
    private static final String ARG_PRODUCT_LIST = "productList";

    private ArrayList<PlantModel> productList;
    private TextView productTotal, productSubtotal, shippingFee, totalAmount;
    private Button confirmButton, downloadInvoiceButton;
    private RecyclerView recyclerView;

    public static BuyFragment newInstance(PlantModel product) {
        BuyFragment fragment = new BuyFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_SINGLE_PRODUCT, product);
        fragment.setArguments(args);
        return fragment;
    }

    public static BuyFragment newInstance(ArrayList<PlantModel> products) {
        BuyFragment fragment = new BuyFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_PRODUCT_LIST, products);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        productList = new ArrayList<>();
        if (getArguments() != null) {
            PlantModel singleProduct = (PlantModel) getArguments().getSerializable(ARG_SINGLE_PRODUCT);
            ArrayList<PlantModel> list = (ArrayList<PlantModel>) getArguments().getSerializable(ARG_PRODUCT_LIST);
            if (list != null) {
                productList = list;
            } else if (singleProduct != null) {
                productList.add(singleProduct);
            }
        }

        if (productList.isEmpty()) {
            Toast.makeText(getContext(), "No product data found", Toast.LENGTH_SHORT).show();
            requireActivity().onBackPressed();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_buy, container, false);

        productTotal = view.findViewById(R.id.productTotal);
        productSubtotal = view.findViewById(R.id.productSubtotal);
        shippingFee = view.findViewById(R.id.shippingFee);
        totalAmount = view.findViewById(R.id.totalAmount);
        confirmButton = view.findViewById(R.id.confirmButton);
        downloadInvoiceButton = view.findViewById(R.id.downloadInvoiceButton);
        recyclerView = view.findViewById(R.id.recyclerViewInvoice);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
        BuyAdapter adapter = new BuyAdapter(getContext(), productList, this);
        recyclerView.setAdapter(adapter);

        updateTotals();

        confirmButton.setOnClickListener(v -> placeOrder());
        downloadInvoiceButton.setOnClickListener(v -> generateInvoicePdf());

        return view;
    }

    @Override
    public void onQuantityChanged() {
        updateTotals();
    }

    @Override
    public void onStockExceeded(PlantModel product, int requestedQuantity) {
        Toast.makeText(getContext(),
                "Cannot add more than " + (int) product.getAvailable() + " items of " + product.getName(),
                Toast.LENGTH_SHORT).show();
    }

    private void updateTotals() {
        double subtotal = 0;
        for (PlantModel p : productList) {
            subtotal += p.getPrice() * p.getQuantity();
        }

        double shipping = subtotal > 0 ? 60.0 : 0.0;
        double total = subtotal + shipping;

        productSubtotal.setText("৳" + String.format("%.2f", subtotal));
        shippingFee.setText("৳" + String.format("%.2f", shipping));
        totalAmount.setText("৳" + String.format("%.2f", total));
        productTotal.setText("Total: ৳" + String.format("%.2f", total));
    }

    private void placeOrder() {
        int userId = SessionManager.getInstance(getContext()).getUserId();
        if (userId == -1) {
            Toast.makeText(getContext(), "Please login first", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check stock availability before placing order
        List<PlantModel> validProducts = new ArrayList<>();
        StringBuilder stockErrors = new StringBuilder();

        for (PlantModel plant : productList) {
            if (plant.getQuantity() > 0) {
                if (plant.getQuantity() > plant.getAvailable()) {
                    stockErrors.append("Only ")
                            .append((int) plant.getAvailable())
                            .append(" items available for ")
                            .append(plant.getName())
                            .append("\n");
                } else {
                    validProducts.add(plant);
                }
            }
        }

        if (!stockErrors.toString().isEmpty()) {
            Toast.makeText(getContext(), stockErrors.toString(), Toast.LENGTH_LONG).show();
            return;
        }

        if (validProducts.isEmpty()) {
            Toast.makeText(getContext(), "Please add quantity for at least one product", Toast.LENGTH_SHORT).show();
            return;
        }

        JSONObject orderData = new JSONObject();

        try {
            orderData.put("user_id", userId);

            JSONArray productsArray = new JSONArray();
            for (PlantModel plant : validProducts) {
                JSONObject productObj = new JSONObject();
                productObj.put("product_id", plant.getId());
                productObj.put("quantity", plant.getQuantity());
                productObj.put("unit_price", plant.getPrice());
                productsArray.put(productObj);
            }
            orderData.put("products", productsArray);

        } catch (JSONException e) {
            Toast.makeText(getContext(), "Error preparing order data", Toast.LENGTH_SHORT).show();
            return;
        }

        RequestQueue queue = Volley.newRequestQueue(getContext());
        JsonObjectRequest request = new JsonObjectRequest(Request.Method.POST, ApiConfig.BASE_URL + "/orders",
                orderData,
                response -> {
                    try {
                        int orderId = response.getInt("order_id");
                        Intent intent = new Intent(getContext(), BkashPaymentActivity.class);
                        intent.putExtra("order_id", orderId);
                        intent.putExtra("total_amount", calculateTotalAmount());
                        startActivity(intent);
                    } catch (JSONException e) {
                        Toast.makeText(getContext(), "Error processing order response", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    String errorMsg = "Failed to place order";
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        errorMsg += ": " + new String(error.networkResponse.data);
                    }
                    Toast.makeText(getContext(), errorMsg, Toast.LENGTH_LONG).show();
                });
        queue.add(request);
    }

    private double calculateTotalAmount() {
        double subtotal = 0;
        for (PlantModel p : productList) {
            subtotal += p.getPrice() * p.getQuantity();
        }
        return subtotal + 60.0;
    }

    private void generateInvoicePdf() {
        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(600, 800, 1).create();
        PdfDocument.Page page = document.startPage(pageInfo);

        Canvas canvas = page.getCanvas();
        Paint paint = new Paint();

        int x = 40;
        int y = 60;

        // Title background
        paint.setColor(Color.parseColor("#2196F3"));
        canvas.drawRect(0, 0, canvas.getWidth(), 100, paint);

        // Invoice title
        paint.setColor(Color.WHITE);
        paint.setTextSize(28f);
        paint.setFakeBoldText(true);
        canvas.drawText("LeafyMart Invoice", x, 65, paint);

        // Customer info
        paint.setColor(Color.BLACK);
        paint.setTextSize(18f);
        paint.setFakeBoldText(false);
        y = 120;

        String userName = SessionManager.getInstance(getContext()).getUserName();
        if (userName == null || userName.isEmpty()) userName = "Guest User";
        canvas.drawText("Customer: " + userName, x, y, paint);

        y += 25;
        String formattedDate = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(new Date());
        canvas.drawText("Date: " + formattedDate, x, y, paint);

        // Table header
        y += 40;
        paint.setColor(Color.parseColor("#F5F5F5"));
        canvas.drawRect(x - 10, y - 20, canvas.getWidth() - 40, y + 20, paint);

        paint.setColor(Color.BLACK);
        paint.setFakeBoldText(true);
        canvas.drawText("Product", x, y, paint);
        canvas.drawText("Qty", x + 250, y, paint);
        canvas.drawText("Price", x + 320, y, paint);
        canvas.drawText("Subtotal", x + 420, y, paint);

        // Table rows
        paint.setFakeBoldText(false);
        paint.setTextSize(16f);
        y += 30;

        double total = 0;
        for (PlantModel product : productList) {
            double subtotal = product.getQuantity() * product.getPrice();

            canvas.drawText(product.getName(), x, y, paint);
            canvas.drawText(String.valueOf(product.getQuantity()), x + 250, y, paint);
            canvas.drawText("৳" + product.getPrice(), x + 320, y, paint);
            canvas.drawText("৳" + subtotal, x + 420, y, paint);

            y += 25;
            total += subtotal;
        }

        // Total
        paint.setStrokeWidth(2);
        canvas.drawLine(x, y + 10, canvas.getWidth() - 40, y + 10, paint);
        y += 40;

        paint.setTextSize(16f);
        paint.setFakeBoldText(false);
        paint.setColor(Color.BLACK);
        canvas.drawText("Shipping Fee: ৳60.00", x, y, paint);
        y += 25;

        paint.setTextSize(20f);
        paint.setFakeBoldText(true);
        paint.setColor(Color.parseColor("#4CAF50"));
        canvas.drawText("Total Amount: ৳" + (total + 60), x, y, paint);

        document.finishPage(page);

        // Save PDF
        File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), "LeafyMarts");
        if (!dir.exists()) dir.mkdirs();

        File file = new File(dir, "Invoice_" + System.currentTimeMillis() + ".pdf");

        try {
            document.writeTo(new FileOutputStream(file));
            Toast.makeText(getContext(), "Invoice saved: " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            Toast.makeText(getContext(), "Error saving invoice", Toast.LENGTH_SHORT).show();
        }

        document.close();
    }
}