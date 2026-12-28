package com.campusfind.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.campusfind.app.adapters.ChatThreadAdapter;
import com.campusfind.app.databinding.ActivityMessagesBinding;
import com.campusfind.app.models.ChatThreadModel;
import com.campusfind.app.repositories.AuthRepository;
import com.campusfind.app.repositories.ChatRepository;
import com.campusfind.app.utils.Constants;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.ValueEventListener;

import java.util.List;

/**
 * Displays the authenticated user's direct message conversations in real time.
 */
public class MessagesActivity extends AppCompatActivity {

    private ActivityMessagesBinding binding;
    private AuthRepository authRepository;
    private ChatRepository chatRepository;
    private ChatThreadAdapter adapter;
    private ValueEventListener threadsListener;
    private String currentUid = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMessagesBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authRepository = new AuthRepository(this);
        chatRepository = new ChatRepository(this);
        currentUid = authRepository.getCurrentUserId();

        if (currentUid.isEmpty()) {
            finish();
            return;
        }

        binding.toolbar.setNavigationOnClickListener(v -> finish());

        adapter = new ChatThreadAdapter(this::openChat);
        binding.rvThreads.setLayoutManager(new LinearLayoutManager(this));
        binding.rvThreads.setAdapter(adapter);
    }

    private void openChat(ChatThreadModel thread) {
        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra(Constants.EXTRA_CHAT_ID, thread.getChatId());
        intent.putExtra(Constants.EXTRA_OTHER_USER_ID, thread.getOtherUserId());
        intent.putExtra(Constants.EXTRA_OTHER_USER_NAME, thread.getOtherUserName());
        intent.putExtra(Constants.EXTRA_OTHER_USER_AVATAR, thread.getOtherUserAvatar());
        intent.putExtra(Constants.EXTRA_REPORT_ID, thread.getReportId());
        intent.putExtra(Constants.EXTRA_REPORT_TITLE, thread.getReportTitle());
        startActivity(intent);
    }

    @Override
    protected void onStart() {
        super.onStart();
        binding.progressMessages.setVisibility(View.VISIBLE);
        threadsListener = chatRepository.observeUserThreads(currentUid,
                new ChatRepository.ThreadListCallback() {
                    @Override
                    public void onSuccess(List<ChatThreadModel> threads) {
                        binding.progressMessages.setVisibility(View.GONE);
                        adapter.submitList(threads);
                        binding.layoutEmptyMessages.setVisibility(
                                threads.isEmpty() ? View.VISIBLE : View.GONE);
                    }

                    @Override
                    public void onError(String message) {
                        binding.progressMessages.setVisibility(View.GONE);
                        binding.layoutEmptyMessages.setVisibility(View.VISIBLE);
                        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                    }
                });
    }

    @Override
    protected void onStop() {
        super.onStop();
        chatRepository.detachUserThreadsListener(currentUid, threadsListener);
        threadsListener = null;
    }
}
