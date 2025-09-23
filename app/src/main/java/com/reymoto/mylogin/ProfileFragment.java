package com.reymoto.mylogin;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ProfileFragment extends Fragment {

    private static final String API_URL = "https://reymoto.swuitapp.com/App/profile.php";
    private String userId;

    // ---------- UI ----------
    private TextView tvUserId, tvFirstName, tvLastName, tvEmail, tvPhone, tvPassword;
    private Button btnSave, btnLogout;
    private ImageView profileImage;

    public static ProfileFragment newInstance(String userId) {
        ProfileFragment fragment = new ProfileFragment();
        Bundle args = new Bundle();
        args.putString("user_id", userId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (getArguments() != null) {
            userId = getArguments().getString("user_id");
        }

        if (userId == null || userId.isEmpty()) {
            SharedPreferences prefs = requireActivity()
                    .getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE);
            userId = prefs.getString("user_id", null);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        // ---------- Top-level views ----------
        tvUserId     = view.findViewById(R.id.tv_user_id);
        profileImage = view.findViewById(R.id.profile_image);
        btnSave      = view.findViewById(R.id.btn_save);
        btnLogout    = view.findViewById(R.id.btn_logout);

        // ---------- Rows ----------
        View rowFirstName = view.findViewById(R.id.row_first_name);
        View rowLastName  = view.findViewById(R.id.row_last_name);   // ✅ Added
        View rowEmail     = view.findViewById(R.id.row_email);
        View rowPhone     = view.findViewById(R.id.row_phone);
        View rowPassword  = view.findViewById(R.id.row_password);

        tvFirstName = rowFirstName.findViewById(R.id.tv_value);
        tvLastName  = rowLastName.findViewById(R.id.tv_value);       // ✅ Added
        tvEmail     = rowEmail.findViewById(R.id.tv_value);
        tvPhone     = rowPhone.findViewById(R.id.tv_value);
        tvPassword  = rowPassword.findViewById(R.id.tv_value);

        // ---------- Listeners ----------
        btnSave.setOnClickListener(v -> updateProfile());
        btnLogout.setOnClickListener(v -> {
            SharedPreferences prefs = requireActivity()
                    .getSharedPreferences("MyAppPrefs", Context.MODE_PRIVATE);
            prefs.edit().clear().apply();
            startActivity(new Intent(getActivity(), LoginActivity.class));
            requireActivity().finish();
        });

        rowFirstName.setOnClickListener(v -> showEditDialog("Edit First Name", tvFirstName));
        rowLastName.setOnClickListener(v -> showEditDialog("Edit Last Name", tvLastName));   // ✅ Added
        rowEmail.setOnClickListener(v -> showEditDialog("Edit Email", tvEmail));
        rowPhone.setOnClickListener(v -> showEditDialog("Edit Phone", tvPhone));
        rowPassword.setOnClickListener(v -> showPasswordDialog());

        fetchProfile();
        return view;
    }

    private void showEditDialog(String title, TextView targetView) {
        EditText input = new EditText(getActivity());
        input.setText(targetView.getText().toString());
        input.setSelection(input.getText().length());

        new AlertDialog.Builder(getActivity())
                .setTitle(title)
                .setView(input)
                .setPositiveButton("Save", (d, w) ->
                        targetView.setText(input.getText().toString().trim()))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showPasswordDialog() {
        View dialogView = LayoutInflater.from(getActivity())
                .inflate(R.layout.dialog_change_password, null);

        EditText etCurrent = dialogView.findViewById(R.id.et_current_password);
        EditText etNew     = dialogView.findViewById(R.id.et_new_password);
        EditText etConfirm = dialogView.findViewById(R.id.et_confirm_password);

        ImageView ivToggleCurrent = dialogView.findViewById(R.id.iv_toggle_current);
        ImageView ivToggleNew     = dialogView.findViewById(R.id.iv_toggle_new);
        ImageView ivToggleConfirm = dialogView.findViewById(R.id.iv_toggle_confirm);

        // Helper to toggle mask/unmask using transformation methods
        View.OnClickListener toggleListener = v -> {
            EditText target;
            ImageView icon = (ImageView) v;

            if (v == ivToggleCurrent)      target = etCurrent;
            else if (v == ivToggleNew)     target = etNew;
            else                            target = etConfirm;

            boolean isMasked = target.getTransformationMethod()
                    instanceof android.text.method.PasswordTransformationMethod;

            if (isMasked) {
                // Show plain text
                target.setTransformationMethod(
                        android.text.method.HideReturnsTransformationMethod.getInstance());
                icon.setImageResource(R.drawable.ic_eye_open);
            } else {
                // Hide text (mask)
                target.setTransformationMethod(
                        android.text.method.PasswordTransformationMethod.getInstance());
                icon.setImageResource(R.drawable.ic_eye_closed);
            }

            // Keep cursor at the end after toggling
            target.setSelection(target.getText().length());
        };

        ivToggleCurrent.setOnClickListener(toggleListener);
        ivToggleNew.setOnClickListener(toggleListener);
        ivToggleConfirm.setOnClickListener(toggleListener);

        new AlertDialog.Builder(getActivity())
                .setTitle("Change Password")
                .setView(dialogView)
                .setPositiveButton("Change", (dialog, which) -> {
                    String current = etCurrent.getText().toString().trim();
                    String newPwd  = etNew.getText().toString().trim();
                    String confirm = etConfirm.getText().toString().trim();

                    if (current.isEmpty() || newPwd.isEmpty() || confirm.isEmpty()) {
                        Toast.makeText(getActivity(),
                                "Please fill all fields.", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    changePassword(current, newPwd, confirm);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void fetchProfile() {
        if (userId == null || userId.isEmpty()) {
            Toast.makeText(getActivity(), "User ID is missing!", Toast.LENGTH_SHORT).show();
            return;
        }

        OkHttpClient client = new OkHttpClient();
        RequestBody body = new FormBody.Builder()
                .add("action", "get_profile")
                .add("user_id", userId)
                .build();

        Request request = new Request.Builder().url(API_URL).post(body).build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (isAdded())
                    requireActivity().runOnUiThread(() ->
                            Toast.makeText(getActivity(), "Network error", Toast.LENGTH_SHORT).show());
            }

            @Override public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                try {
                    String resString = response.body().string();
                    JSONObject json = new JSONObject(resString);
                    if (json.getBoolean("success")) {
                        JSONObject data = json.getJSONObject("data");
                        String first = data.optString("first_name", "");
                        String last  = data.optString("last_name", "");
                        String email = data.optString("email", "");
                        String phone = data.optString("phone_number", "");

                        if (isAdded()) {
                            requireActivity().runOnUiThread(() -> {
                                tvUserId.setText("User ID: " + userId);
                                tvFirstName.setText(first);
                                tvLastName.setText(last);
                                tvEmail.setText(email);
                                tvPhone.setText(phone);
                                tvPassword.setText("********");
                            });
                        }
                    } else if (isAdded()) {
                        requireActivity().runOnUiThread(() ->
                                Toast.makeText(getActivity(),
                                        json.optString("message"),
                                        Toast.LENGTH_SHORT).show());
                    }
                } catch (Exception e) { e.printStackTrace(); }
            }
        });
    }

    private void updateProfile() {
        if (userId == null || userId.isEmpty()) {
            Toast.makeText(getActivity(), "User ID is missing!", Toast.LENGTH_SHORT).show();
            return;
        }

        OkHttpClient client = new OkHttpClient();
        RequestBody body = new FormBody.Builder()
                .add("action", "update_profile")
                .add("user_id", userId)
                .add("first_name", tvFirstName.getText().toString())
                .add("last_name", tvLastName.getText().toString())
                .add("email", tvEmail.getText().toString())
                .add("phone_number", tvPhone.getText().toString())
                .build();

        Request request = new Request.Builder().url(API_URL).post(body).build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (isAdded())
                    requireActivity().runOnUiThread(() ->
                            Toast.makeText(getActivity(), "Network error", Toast.LENGTH_SHORT).show());
            }

            @Override public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                try {
                    JSONObject json = new JSONObject(response.body().string());
                    if (isAdded())
                        requireActivity().runOnUiThread(() ->
                                Toast.makeText(getActivity(),
                                        json.optString("message"),
                                        Toast.LENGTH_SHORT).show());
                } catch (Exception e) { e.printStackTrace(); }
            }
        });
    }

    private void changePassword(String current, String newPwd, String confirm) {
        OkHttpClient client = new OkHttpClient();
        RequestBody body = new FormBody.Builder()
                .add("action", "change_password")
                .add("user_id", userId)
                .add("current_password", current)
                .add("new_password", newPwd)
                .add("confirm_password", confirm)
                .build();

        Request request = new Request.Builder().url(API_URL).post(body).build();

        client.newCall(request).enqueue(new Callback() {
            @Override public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (isAdded())
                    requireActivity().runOnUiThread(() ->
                            Toast.makeText(getActivity(), "Network error", Toast.LENGTH_SHORT).show());
            }

            @Override public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                try {
                    JSONObject json = new JSONObject(response.body().string());
                    if (isAdded())
                        requireActivity().runOnUiThread(() ->
                                Toast.makeText(getActivity(),
                                        json.optString("message"),
                                        Toast.LENGTH_SHORT).show());
                } catch (Exception e) { e.printStackTrace(); }
            }
        });
    }
}
