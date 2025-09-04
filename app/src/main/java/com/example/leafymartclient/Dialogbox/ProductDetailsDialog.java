package com.example.leafymartclient.Dialogbox;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.request.RequestOptions;
import com.example.leafymartclient.Fragments.BuyFragment;
import com.example.leafymartclient.Manager.CartManager;
import com.example.leafymartclient.Model.PlantModel;
import com.example.leafymartclient.R;
import com.example.leafymartclient.Structure.ApiConfig;
import com.squareup.picasso.Picasso;

public class ProductDetailsDialog extends AlertDialog {

    private final PlantModel product;
    private final FragmentActivity activity;

    public ProductDetailsDialog(FragmentActivity activity, PlantModel product) {
        super(activity);
        this.activity = activity;
        this.product = product;
        requestWindowFeature(Window.FEATURE_NO_TITLE);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setupDialogLayout();
    }

    private void setupDialogLayout() {
        int padding = dpToPx(20);
        int imageHeight = dpToPx(200);

        LinearLayout mainContainer = new LinearLayout(getContext());
        mainContainer.setOrientation(LinearLayout.VERTICAL);
        mainContainer.setPadding(padding, padding, padding, padding);
        mainContainer.setBackground(createRoundedBackground(Color.WHITE, dpToPx(16)));
        mainContainer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        ));

        // Product Image
        ImageView productImage = new ImageView(getContext());
        LinearLayout.LayoutParams imageParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                imageHeight);
        imageParams.bottomMargin = dpToPx(16);
        productImage.setLayoutParams(imageParams);
        productImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        loadProductImage(product, productImage);

        // Product Name
        TextView nameText = new TextView(getContext());
        nameText.setText(product.getName());
        nameText.setTextSize(20f);
        nameText.setTypeface(null, android.graphics.Typeface.BOLD);
        nameText.setTextColor(Color.BLACK);
        nameText.setPadding(0, 0, 0, dpToPx(8));

        // Category
        TextView categoryText = new TextView(getContext());
        categoryText.setText("Category: " + product.getCategory());
        categoryText.setTextSize(14f);
        categoryText.setTextColor(Color.GRAY);
        categoryText.setPadding(0, 0, 0, dpToPx(8));

        // Description
        TextView descriptionText = new TextView(getContext());
        descriptionText.setText(product.getDescription());
        descriptionText.setTextSize(14f);
        descriptionText.setTextColor(Color.DKGRAY);
        descriptionText.setPadding(0, 0, 0, dpToPx(12));
        descriptionText.setMaxLines(3);

        // Stock Information
        TextView stockText = new TextView(getContext());
        if (product.getAvailable() <= 0) {
            stockText.setText("Out of Stock");
            stockText.setTextColor(Color.RED);
        } else {
            stockText.setText("In Stock: " + (int) product.getAvailable() + " available");
            stockText.setTextColor(Color.parseColor("#388E3C"));
        }
        stockText.setTextSize(14f);
        stockText.setPadding(0, 0, 0, dpToPx(8));

        // Sold Count
        TextView soldText = new TextView(getContext());
        soldText.setText("Sold: " + product.getSold());
        soldText.setTextSize(14f);
        soldText.setTextColor(Color.DKGRAY);
        soldText.setPadding(0, 0, 0, dpToPx(12));

        // Price
        TextView priceText = new TextView(getContext());
        priceText.setText(String.format("৳%.2f", product.getPrice()));
        priceText.setTextSize(22f);
        priceText.setTypeface(null, android.graphics.Typeface.BOLD);
        priceText.setTextColor(Color.parseColor("#2E7D32"));
        priceText.setPadding(0, 0, 0, dpToPx(20));

        // Button Container
        LinearLayout buttonContainer = new LinearLayout(getContext());
        buttonContainer.setOrientation(LinearLayout.VERTICAL);
        buttonContainer.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        // Add to Cart Button
        android.widget.Button addToCartButton = new android.widget.Button(getContext());
        addToCartButton.setText("Add to Cart");
        addToCartButton.setTextColor(Color.WHITE);
        addToCartButton.setBackground(createRoundedBackground(Color.parseColor("#FF6F00"), dpToPx(8)));
        addToCartButton.setAllCaps(false);
        addToCartButton.setTextSize(16f);
        addToCartButton.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dpToPx(48)
        ));

        // Disable button if out of stock
        if (product.getAvailable() <= 0) {
            addToCartButton.setEnabled(false);
            addToCartButton.setBackground(createRoundedBackground(Color.parseColor("#BDBDBD"), dpToPx(8)));
        }

        addToCartButton.setOnClickListener(v -> {
            if (product.getAvailable() <= 0) {
                Toast.makeText(getContext(), "Product is out of stock", Toast.LENGTH_SHORT).show();
                return;
            }

            int userId = com.example.leafymartclient.Manager.SessionManager.getInstance(getContext()).getUserId();
            if (userId == -1) {
                Toast.makeText(getContext(), "Please login first", Toast.LENGTH_SHORT).show();
                return;
            }

            CartManager.getInstance(getContext()).addToCart(userId, product.getId(), 1, new CartManager.CartCallback() {
                @Override
                public void onSuccess() {
                    Toast.makeText(getContext(), "Added to cart", Toast.LENGTH_SHORT).show();
                    dismiss();
                }

                @Override
                public void onFailure(String error) {
                    Toast.makeText(getContext(), "Failed to add to cart: " + error, Toast.LENGTH_SHORT).show();
                }
            });
        });

        // Buy Now Button
        android.widget.Button buyNowButton = new android.widget.Button(getContext());
        buyNowButton.setText("Buy Now");
        buyNowButton.setTextColor(Color.WHITE);
        buyNowButton.setBackground(createRoundedBackground(Color.parseColor("#388E3C"), dpToPx(8)));
        buyNowButton.setAllCaps(false);
        buyNowButton.setTextSize(16f);
        LinearLayout.LayoutParams buyBtnParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dpToPx(48));
        buyBtnParams.topMargin = dpToPx(12);
        buyNowButton.setLayoutParams(buyBtnParams);

        // Disable button if out of stock
        if (product.getAvailable() <= 0) {
            buyNowButton.setEnabled(false);
            buyNowButton.setBackground(createRoundedBackground(Color.parseColor("#BDBDBD"), dpToPx(8)));
        }

        buyNowButton.setOnClickListener(v -> {
            if (product.getAvailable() <= 0) {
                Toast.makeText(getContext(), "Product is out of stock", Toast.LENGTH_SHORT).show();
                return;
            }

            // Create a list with single product for buying
            java.util.ArrayList<PlantModel> productsToBuy = new java.util.ArrayList<>();
            productsToBuy.add(product);

            BuyFragment fragment = BuyFragment.newInstance(productsToBuy);
            activity.getSupportFragmentManager().beginTransaction()
                    .replace(R.id.frame_layout, fragment)
                    .addToBackStack(null)
                    .commit();
            dismiss();
        });

        // Add buttons to container
        buttonContainer.addView(addToCartButton);
        buttonContainer.addView(buyNowButton);

        // Add all views to main container
        mainContainer.addView(productImage);
        mainContainer.addView(nameText);
        mainContainer.addView(categoryText);
        mainContainer.addView(descriptionText);
        mainContainer.addView(stockText);
        mainContainer.addView(soldText);
        mainContainer.addView(priceText);
        mainContainer.addView(buttonContainer);

        setContentView(mainContainer);
    }

    private void loadProductImage(PlantModel product, ImageView imageView) {
        String imageUrl = product.getImageUrl();

        if (imageUrl == null || imageUrl.isEmpty() || imageUrl.equals("null")) {
            imageView.setImageResource(R.drawable.add_face);
            return;
        }

        if (!imageUrl.startsWith("http")) {
            imageUrl = ApiConfig.BASE_URL + imageUrl;
        }

        try {
            Picasso.get()
                    .load(imageUrl)
                    .placeholder(R.drawable.add_face)
                    .error(R.drawable.add_face)
                    .resize(400, 400)
                    .centerCrop()
                    .into(imageView);
        } catch (Exception e) {
            imageView.setImageResource(R.drawable.add_face);
        }
    }

    private GradientDrawable createRoundedBackground(int color, int cornerRadiusPx) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(cornerRadiusPx);
        return shape;
    }

    @Override
    protected void onStart() {
        super.onStart();
        Window window = getWindow();
        if (window != null) {
            int width = (int) (getContext().getResources().getDisplayMetrics().widthPixels * 0.85);
            window.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setGravity(Gravity.CENTER);
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.setDimAmount(0.6f);
        }
    }

    private int dpToPx(int dp) {
        float density = getContext().getResources().getDisplayMetrics().density;
        return (int) (dp * density + 0.5f);
    }
}