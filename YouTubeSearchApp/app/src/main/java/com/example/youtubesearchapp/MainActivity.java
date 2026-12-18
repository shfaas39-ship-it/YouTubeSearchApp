package com.example.youtubesearchapp;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.NoConnectionError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.TimeoutError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final String API_KEY = "AIzaSyAEk7F_bbhTFUWxwJXDn5fzxviwCJYk7EY";
    private static final int MAX_RESULTS = 15;

    private EditText etSearch;
    private Button btnSearch;
    private ProgressBar progressBar;
    private TextView tvStatus;
    private RecyclerView recyclerView;

    private VideoAdapter adapter;
    private List<VideoItem> videoList;
    private RequestQueue requestQueue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        etSearch = findViewById(R.id.etSearch);
        btnSearch = findViewById(R.id.btnSearch);
        progressBar = findViewById(R.id.progressBar);
        tvStatus = findViewById(R.id.tvStatus);
        recyclerView = findViewById(R.id.recyclerView);

        videoList = new ArrayList<>();
        adapter = new VideoAdapter(this, videoList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        requestQueue = Volley.newRequestQueue(this);

        btnSearch.setOnClickListener(v -> performSearch());

        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch();
                return true;
            }
            return false;
        });
    }

    private void performSearch() {
        String query = etSearch.getText().toString().trim();

        if (query.isEmpty()) {
            etSearch.setError("الرجاء إدخال كلمة للبحث");
            Toast.makeText(this, "أدخل كلمة بحث أولاً", Toast.LENGTH_SHORT).show();
            return;
        }

        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null && getCurrentFocus() != null) {
            imm.hideSoftInputFromWindow(getCurrentFocus().getWindowToken(), 0);
        }

        if (API_KEY == null || API_KEY.trim().isEmpty()) {
            showError("خطأ: مفتاح API غير موجود!");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        tvStatus.setVisibility(View.GONE);
        recyclerView.setVisibility(View.GONE);

        String encodedQuery = Uri.encode(query);
        String url = "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&q="
                + encodedQuery + "&maxResults=" + MAX_RESULTS + "&key=" + API_KEY;

        JsonObjectRequest request = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    parseYouTubeResponse(response);
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    if (error instanceof NoConnectionError || error instanceof TimeoutError) {
                        showError("فشل الاتصال بالإنترنت. تحقق من الشبكة وحاول مرة أخرى.");
                    } else if (error.networkResponse != null && (error.networkResponse.statusCode == 400 || error.networkResponse.statusCode == 403)) {
                        showError("مفتاح API غير صالح أو تم تجاوز الحد المسموح للطلبات.");
                    } else {
                        showError("حدث خطأ أثناء جلب البيانات من الخادم.");
                    }
                });

        requestQueue.add(request);
    }

    private void parseYouTubeResponse(JSONObject response) {
        try {
            videoList.clear();
            JSONArray items = response.getJSONArray("items");

            if (items.length() == 0) {
                showError("لا توجد نتائج مطابقة لبحثك.");
                return;
            }

            for (int i = 0; i < items.length(); i++) {
                JSONObject item = items.getJSONObject(i);
                JSONObject snippet = item.getJSONObject("snippet");

                String title = snippet.getString("title");
                String description = snippet.optString("description", "");
                String publishTime = snippet.getString("publishedAt");
                String channelTitle = snippet.getString("channelTitle");

                JSONObject thumbnails = snippet.getJSONObject("thumbnails");
                String thumbnailUrl = thumbnails.getJSONObject("high").getString("url");

                videoList.add(new VideoItem(title, description, publishTime, channelTitle, thumbnailUrl));
            }

            adapter.notifyDataSetChanged();
            recyclerView.setVisibility(View.VISIBLE);
            tvStatus.setVisibility(View.GONE);

        } catch (JSONException e) {
            showError("خطأ في قراءة البيانات المستلمة.");
        }
    }

    private void showError(String message) {
        recyclerView.setVisibility(View.GONE);
        tvStatus.setVisibility(View.VISIBLE);
        tvStatus.setText(message);
    }
}