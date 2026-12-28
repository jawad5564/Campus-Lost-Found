package com.campusfind.app.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.campusfind.app.R;
import com.campusfind.app.adapters.ChatMessageAdapter;
import com.campusfind.app.databinding.ActivityChatBinding;
import com.campusfind.app.models.ChatMessageModel;
import com.campusfind.app.models.UserModel;
import com.campusfind.app.repositories.AuthRepository;
import com.campusfind.app.repositories.ChatRepository;
import com.campusfind.app.repositories.UserRepository;
import com.campusfind.app.utils.Constants;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.database.ValueEventListener;

import java.util.List;

/**
 * Real-time 1-to-1 private messaging screen scoped to two students and a report.
 */
public class ChatActivity extends AppCompatActivity {

    private ActivityChatBinding binding;
    private AuthRepository authRepository;
    private UserRepository userRepository;
    private ChatRepository chatRepository;
    private ChatMessageAdapter adapter;

    private String currentUid = "";
    private String currentUserName = "Campus Student";
    private String currentUserAvatar = "";

    private String chatId = "";
    private String otherUserId = "";
    private String otherUserName = "Campus Student";
    private String otherUserAvatar = "";
    private String reportId = "";
    private String reportTitle = "";

    private ValueEventListener messagesListener;
    private boolean isSending = false;
    private boolean needsReattachAfterSend = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityChatBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        authRepository = new AuthRepository(this);
        userRepository = new UserRepository(this);
        chatRepository = new ChatRepository(this);

        currentUid = authRepository.getCurrentUserId();
        if (currentUid.isEmpty()) {
            finish();
            return;
        }

        otherUserId = safeExtra(Constants.EXTRA_OTHER_USER_ID);
        otherUserName = safeExtra(Constants.EXTRA_OTHER_USER_NAME);
        if (otherUserName.isEmpty()) {
            otherUserName = "Campus Student";
        }
        otherUserAvatar = safeExtra(Constants.EXTRA_OTHER_USER_AVATAR);
        reportId = safeExtra(Constants.EXTRA_REPORT_ID);
        reportTitle = safeExtra(Constants.EXTRA_REPORT_TITLE);
        chatId = safeExtra(Constants.EXTRA_CHAT_ID);

        if (otherUserId.isEmpty() || otherUserId.equals(currentUid)) {
            Toast.makeText(this, "Cannot start chat with this user.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (chatId.isEmpty()) {
            chatId = ChatRepository.buildChatId(currentUid, otherUserId, reportId);
        }

        binding.toolbar.setTitle(otherUserName);
        if (!reportTitle.isEmpty()) {
            binding.toolbar.setSubtitle(getString(R.string.chat_about_format, reportTitle));
        }
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        adapter = new ChatMessageAdapter(currentUid);
        LinearLayoutManager lm = new LinearLayoutManager(this);
        lm.setStackFromEnd(true);
        binding.rvChatMessages.setLayoutManager(lm);
        binding.rvChatMessages.setAdapter(adapter);

        binding.btnSendMessage.setOnClickListener(v -> sendCurrentMessage());

        loadCurrentUserInfo();
    }

    private void loadCurrentUserInfo() {
        userRepository.getUserProfileOnce(currentUid, new UserRepository.UserCallback() {
            @Override
            public void onSuccess(UserModel user) {
                if (!user.getFullName().isEmpty()) {
                    currentUserName = user.getFullName();
                }
                currentUserAvatar = user.getProfileImageUrl();
            }

            @Override
            public void onError(String message) {
                // Keep defaults.
            }
        });
    }

    private void sendCurrentMessage() {
        if (isSending) {
            return;
        }
        String text = binding.etMessageInput.getText() != null
                ? binding.etMessageInput.getText().toString().trim() : "";
        if (text.isEmpty()) {
            return;
        }

        isSending = true;
        binding.btnSendMessage.setEnabled(false);

        chatRepository.sendMessage(
                chatId,
                currentUid,
                currentUserName,
                currentUserAvatar,
                otherUserId,
                otherUserName,
                otherUserAvatar,
                reportId,
                reportTitle,
                text,
                new ChatRepository.SimpleCallback() {
                    @Override
                    public void onSuccess() {
                        isSending = false;
                        binding.btnSendMessage.setEnabled(true);
                        binding.etMessageInput.setText("");
                        if (needsReattachAfterSend) {
                            needsReattachAfterSend = false;
                            attachMessagesListener();
                        }
                    }

                    @Override
                    public void onError(String message) {
                        isSending = false;
                        binding.btnSendMessage.setEnabled(true);
                        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                    }
                }
        );
    }

    private String safeExtra(String key) {
        String val = getIntent().getStringExtra(key);
        return val != null ? val.trim() : "";
    }

    private void attachMessagesListener() {
        chatRepository.detachMessagesListener(chatId, messagesListener);
        messagesListener = chatRepository.observeMessages(chatId,
                new ChatRepository.MessageListCallback() {
                    @Override
                    public void onSuccess(List<ChatMessageModel> messages) {
                        binding.progressChat.setVisibility(View.GONE);
                        needsReattachAfterSend = false;
                        adapter.submitList(messages);
                        binding.tvChatEmpty.setVisibility(
                                messages.isEmpty() ? View.VISIBLE : View.GONE);
                        if (!messages.isEmpty()) {
                            binding.rvChatMessages.scrollToPosition(messages.size() - 1);
                            chatRepository.markThreadRead(currentUid, chatId);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        binding.progressChat.setVisibility(View.GONE);
                        // For brand new threads before first message, rules deny reading non-existent node.
                        if (message != null && message.toLowerCase().contains("permission")) {
                            needsReattachAfterSend = true;
                            binding.tvChatEmpty.setVisibility(View.VISIBLE);
                        } else {
                            Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
                        }
                    }
                });
    }

    @Override
    protected void onStart() {
        super.onStart();
        chatRepository.markThreadRead(currentUid, chatId);
        binding.progressChat.setVisibility(View.VISIBLE);
        attachMessagesListener();
    }

    @Override
    protected void onStop() {
        super.onStop();
        chatRepository.detachMessagesListener(chatId, messagesListener);
        messagesListener = null;
    }
}
