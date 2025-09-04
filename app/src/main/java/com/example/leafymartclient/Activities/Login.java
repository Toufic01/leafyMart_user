package com.example.leafymartclient.Activities;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;
import com.example.leafymartclient.Manager.FavoriteManager;
import com.example.leafymartclient.Manager.SessionManager;
import com.example.leafymartclient.R;
import com.example.leafymartclient.Structure.ApiConfig;
import com.example.leafymartclient.Structure.MySingleton;


import org.json.JSONException;
import org.json.JSONObject;

public class Login extends AppCompatActivity {

    EditText email, password;
    Button login;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_login);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });


        email = findViewById(R.id.user_login);
        password = findViewById(R.id.user_password);
        login = findViewById(R.id.btn_login);


        TextView tvForget = findViewById(R.id.tv_forgot_password);
        tvForget.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showVerifyEmailDialog();
            }
        });


        login.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                String usr_email, usr_passwrod;


                usr_email = email.getText().toString();
                usr_passwrod = password.getText().toString();

                if (usr_email.isEmpty() || usr_passwrod.isEmpty()) {

                    Toast.makeText(Login.this, "Please Compelete all the information for login", Toast.LENGTH_SHORT).show();
                    return;
                } else {

                    // Login code will be done here


                    String url = ApiConfig.BASE_URL + "/login";

                    JSONObject jsonBody = new JSONObject();
                    try {
                        jsonBody.put("email", usr_email);
                    } catch (JSONException e) {
                        throw new RuntimeException(e);
                    }
                    try {
                        jsonBody.put("password", usr_passwrod);
                    } catch (JSONException e) {
                        throw new RuntimeException(e);
                    }

                    JsonObjectRequest request = new JsonObjectRequest(Request.Method.POST, url,
                            jsonBody, response -> {


                        try {
                            String message = response.getString("message");
                            if (message.equals("Login success")) {
                                int userId = response.getInt("user_id");
                                String name = response.getString("name");

                                Toast.makeText(Login.this, "Welcome " + name, Toast.LENGTH_SHORT).show();

                                // Save user ID globally (optional)
// Save user ID globally
                                SessionManager.getInstance(getApplicationContext()).setUserId(userId);
                                SessionManager.getInstance(getApplicationContext()).setUserName(name);
                                SessionManager.getInstance(getApplicationContext()).saveUserId(userId);
// ✅ Set userId in FavoriteManager (THIS USES setUserId METHOD)
                                FavoriteManager.get(getApplicationContext()).setUserId(userId);

// ✅ Pull favorites from server after login (USES pullFromServer METHOD)
                                FavoriteManager.get(getApplicationContext()).pullFromServer();

                                // Redirect to main or dashboard
                                Intent intent = new Intent(Login.this, MainActivity.class);
                                startActivity(intent);
                                finish();
                            } else {
                                Toast.makeText(Login.this, "Login failed", Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                            Toast.makeText(Login.this, "Unexpected error", Toast.LENGTH_SHORT).show();
                        }
                    },
                            error -> {
                                Toast.makeText(Login.this, "Login failed: " + error.getMessage(), Toast.LENGTH_LONG).show();
                                error.printStackTrace();
                            }
                    );

                    MySingleton.get(Login.this).add(request);

                }
            }
        });
    }

    private void showVerifyEmailDialog() {


        LayoutInflater inflater = LayoutInflater.from(this);
        @SuppressLint("ResourceType") View dialogView = inflater.inflate(R.drawable.dialog_verify_email, null);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(true)
                .create();


        EditText etEmail = dialogView.findViewById(R.id.et_verify_email);

        dialogView.findViewById(R.id.et_verify_email).requestFocus();

        dialog.setButton(AlertDialog.BUTTON_POSITIVE, "Verify", (d, which) -> {
            String emailText = etEmail.getText().toString().trim();
            if (emailText.isEmpty()) {
                Toast.makeText(this, "Enter your email", Toast.LENGTH_SHORT).show();
                return;
            }
            verifyEmailOnServer(emailText, success -> {
                if (success) {
                    dialog.dismiss();
                    showNewPasswordDialog(emailText);
                } else {
                    Toast.makeText(this, "Email not registered", Toast.LENGTH_SHORT).show();
                }
            });
        });
        dialog.setButton(AlertDialog.BUTTON_NEGATIVE, "Cancel", (d, which) -> dialog.dismiss());
        dialog.show();
    }

    private void verifyEmailOnServer(String email, final java.util.function.Consumer<Boolean> callback) {
        String url = ApiConfig.BASE_URL + "/verify_email";
        JSONObject body = new JSONObject();
        try { body.put("email", email); } catch (JSONException e) { e.printStackTrace(); callback.accept(false); return; }

        JsonObjectRequest req = new JsonObjectRequest(Request.Method.POST, url, body,
                response -> {
                    boolean ok = response.optBoolean("success", false);
                    callback.accept(ok);
                },
                error -> {
                    error.printStackTrace();
                    callback.accept(false);
                });
        MySingleton.get(this).add(req);
    }
    private void showNewPasswordDialog(String userEmail) {
        LayoutInflater inflater = LayoutInflater.from(this);
        @SuppressLint("ResourceType") View dialogView = inflater.inflate(R.drawable.dialog_new_password, null);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setView(dialogView)
                .setCancelable(true)
                .create();

        EditText etNew = dialogView.findViewById(R.id.et_new_password);
        EditText etConfirm = dialogView.findViewById(R.id.et_confirm_password);

        dialog.setButton(AlertDialog.BUTTON_POSITIVE, "Update", (d, which) -> {
            String p1 = etNew.getText().toString();
            String p2 = etConfirm.getText().toString();
            if (p1.length() < 6) {
                Toast.makeText(this, "Password must be at least 6 characters", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!p1.equals(p2)) {
                Toast.makeText(this, "Passwords do not match", Toast.LENGTH_SHORT).show();
                return;
            }
            updatePasswordOnServer(userEmail, p1, success -> {
                if (success) {
                    Toast.makeText(this, "Password updated. Use new password to login.", Toast.LENGTH_LONG).show();
                    dialog.dismiss();
                } else {
                    Toast.makeText(this, "Update failed. Try again.", Toast.LENGTH_SHORT).show();
                }
            });
        });
        dialog.setButton(AlertDialog.BUTTON_NEGATIVE, "Cancel", (d, which) -> dialog.dismiss());
        dialog.show();
    }

    private void updatePasswordOnServer(String email, String newPassword, final java.util.function.Consumer<Boolean> callback) {
        String url = ApiConfig.BASE_URL + "/update_password";
        JSONObject body = new JSONObject();
        try {
            body.put("email", email);
            body.put("new_password", newPassword);
        } catch (JSONException e) { e.printStackTrace(); callback.accept(false); return; }

        JsonObjectRequest req = new JsonObjectRequest(Request.Method.POST, url, body,
                response -> {
                    boolean ok = response.optBoolean("success", false);
                    callback.accept(ok);
                },
                error -> {
                    error.printStackTrace();
                    callback.accept(false);
                });
        MySingleton.get(this).add(req);
    }
}