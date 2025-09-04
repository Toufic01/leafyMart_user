package com.example.leafymartclient.Fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.toolbox.JsonArrayRequest;
import com.example.leafymartclient.Adapter.PlantAdapter;
import com.example.leafymartclient.Model.PlantModel;
import com.example.leafymartclient.R;
import com.example.leafymartclient.Structure.ApiConfig;
import com.example.leafymartclient.Structure.MySingleton;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;

public class categories_viewAll extends Fragment {

    private static final String ARG_CATEGORY = "category";
    private String categoryName;

    private RecyclerView recyclerView;
    private PlantAdapter plantAdapter;
    private final ArrayList<PlantModel> plantList = new ArrayList<>();

    public categories_viewAll() {
        // Required empty constructor
    }

    public static categories_viewAll newInstance(String category) {
        categories_viewAll fragment = new categories_viewAll();
        Bundle args = new Bundle();
        args.putString(ARG_CATEGORY, category);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_categories_view_all, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);

        if (getArguments() != null) {
            categoryName = getArguments().getString(ARG_CATEGORY);
            // Set title based on category
            if (getActivity() != null) {
                getActivity().setTitle(categoryName + " Products");
            }
        }

        recyclerView = v.findViewById(R.id.trending_categories_recyclerView);
        recyclerView.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        plantAdapter = new PlantAdapter(requireContext(), plantList, PlantAdapter.VIEW_TYPE_TRENDING);
        recyclerView.setAdapter(plantAdapter);

        fetchCategoryProducts(categoryName);
    }

    private void fetchCategoryProducts(String categoryName) {
        String url = ApiConfig.BASE_URL + "/products";

        // Use query parameters instead of request body for GET
        if (categoryName != null && !categoryName.isEmpty()) {
            try {
                String encodedCategory = URLEncoder.encode(categoryName, "UTF-8");
                url += "?category=" + encodedCategory;
            } catch (UnsupportedEncodingException e) {
                Toast.makeText(getContext(), "Encoding error", Toast.LENGTH_SHORT).show();
                return;
            }
        }

        JsonArrayRequest request = new JsonArrayRequest(
                Request.Method.GET,
                url,
                null,
                response -> {
                    plantList.clear();
                    parseArray(response);
                    plantAdapter.notifyDataSetChanged();

                    if (plantList.isEmpty()) {
                        Toast.makeText(getContext(), "No products found in " + categoryName, Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(getContext(), "Found " + plantList.size() + " products", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    Toast.makeText(getContext(), "Error loading products: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    error.printStackTrace();
                }
        );

        MySingleton.get(requireContext()).add(request);
    }

    private void parseArray(JSONArray arr) {
        for (int i = 0; i < arr.length(); i++) {
            try {
                JSONObject o = arr.getJSONObject(i);

                // Debug: Log the JSON object
                Log.d("categories_viewAll", "Product JSON: " + o.toString());

                String imageUrl = o.optString("image_url");
                if (imageUrl == null || imageUrl.trim().isEmpty() || imageUrl.equalsIgnoreCase("null")) {
                    imageUrl = null;
                } else if (!imageUrl.startsWith("http")) {
                    imageUrl = ApiConfig.BASE_URL + "/" + imageUrl;
                }

                // Extract available field
                double available = 0;
                try {
                    if (o.has("available")) {
                        available = o.getDouble("available");
                    } else if (o.has("total_item")) {
                        available = o.getDouble("total_item");
                    }
                } catch (Exception e) {
                    Log.e("categories_viewAll", "Error parsing available field: " + e.getMessage());
                }

                PlantModel plant = new PlantModel(
                        o.optInt("id"),
                        o.optString("name"),
                        o.optDouble("price"),
                        o.optString("category", ""),
                        imageUrl,
                        o.optString("description", ""),
                        available,
                        o.optInt("people_rates", 0),
                        o.optInt("sold", 0)
                );

                Log.d("categories_viewAll", plant.debugStockInfo());
                plantList.add(plant);

            } catch (JSONException e) {
                e.printStackTrace();
                Log.e("categories_viewAll", "Error parsing product at index " + i + ": " + e.getMessage());
            }
        }
    }
}