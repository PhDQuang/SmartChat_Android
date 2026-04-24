package hcmute.edu.vn.smartchat.activities;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

import hcmute.edu.vn.smartchat.R;
import hcmute.edu.vn.smartchat.adapters.MessageAdapter;
import hcmute.edu.vn.smartchat.adapters.SuggestionAdapter;
import hcmute.edu.vn.smartchat.listeners.RepositoryCallback;
import hcmute.edu.vn.smartchat.models.AIReplyResponse;
import hcmute.edu.vn.smartchat.models.Chat;
import hcmute.edu.vn.smartchat.models.Message;
import hcmute.edu.vn.smartchat.repositories.AIRepository;
import hcmute.edu.vn.smartchat.repositories.ChatRepository;
import hcmute.edu.vn.smartchat.repositories.UserRepository;
import hcmute.edu.vn.smartchat.utils.Constants;
import hcmute.edu.vn.smartchat.utils.UiUtils;
import hcmute.edu.vn.smartchat.utils.ValidationUtils;

public class ChatActivity extends AppCompatActivity {
    private final ChatRepository chatRepository = new ChatRepository();
    private final AIRepository aiRepository = new AIRepository();
    private final UserRepository userRepository = new UserRepository();
    private final List<Message> messages = new ArrayList<>();
    private final List<String> suggestions = new ArrayList<>();

    private MessageAdapter messageAdapter;
    private SuggestionAdapter suggestionAdapter;
    private RecyclerView recyclerMessages;
    private TextInputEditText edtMessage;
    private TextView tvTitle;
    private Chat currentChat;
    private String currentTone = Constants.TONE_POLITE;
    private String currentUserName = "Người dùng";

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::sendSelectedImage);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        tvTitle = findViewById(R.id.tvTitle);
        recyclerMessages = findViewById(R.id.recyclerMessages);
        edtMessage = findViewById(R.id.edtMessage);
        tvTitle.setText(getIntent().getStringExtra(Constants.EXTRA_CHAT_TITLE));

        messageAdapter = new MessageAdapter(messages, this::translateMessage);
        recyclerMessages.setLayoutManager(new LinearLayoutManager(this));
        recyclerMessages.setAdapter(messageAdapter);

        RecyclerView recyclerSuggestions = findViewById(R.id.recyclerSuggestions);
        recyclerSuggestions.setLayoutManager(
                new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        suggestionAdapter = new SuggestionAdapter(suggestions, suggestion -> edtMessage.setText(suggestion));
        recyclerSuggestions.setAdapter(suggestionAdapter);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSend).setOnClickListener(v -> sendTextMessage());
        findViewById(R.id.btnImage).setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        findViewById(R.id.btnTone).setOnClickListener(v -> chooseTone());
        findViewById(R.id.btnSummary).setOnClickListener(v -> summarizeConversation());
        findViewById(R.id.btnRefreshAi).setOnClickListener(v -> fetchSmartReplies());

        userRepository.getCurrentUser(new RepositoryCallback<hcmute.edu.vn.smartchat.models.User>() {
            @Override
            public void onSuccess(hcmute.edu.vn.smartchat.models.User data) {
                currentUserName = data.getName();
            }

            @Override
            public void onError(String message) {
            }
        });

        String chatId = getIntent().getStringExtra(Constants.EXTRA_CHAT_ID);
        if (chatId == null) {
            UiUtils.toast(this, "Thiếu chatId");
            finish();
            return;
        }
        chatRepository.getChat(chatId, new RepositoryCallback<Chat>() {
            @Override
            public void onSuccess(Chat data) {
                currentChat = data;
                observeMessages();
            }

            @Override
            public void onError(String message) {
                UiUtils.toast(ChatActivity.this, message);
                finish();
            }
        });
    }

    private void observeMessages() {
        chatRepository.observeMessages(currentChat.getChatId(), new RepositoryCallback<List<Message>>() {
            @Override
            public void onSuccess(List<Message> data) {
                messages.clear();
                messages.addAll(data);
                messageAdapter.notifyDataSetChanged();
                if (!messages.isEmpty()) {
                    recyclerMessages.scrollToPosition(messages.size() - 1);
                }
                if (suggestions.isEmpty()) {
                    fetchSmartReplies();
                }
            }

            @Override
            public void onError(String message) {
                UiUtils.toast(ChatActivity.this, message);
            }
        });
    }

    private void sendTextMessage() {
        String content = edtMessage.getText() == null ? "" : edtMessage.getText().toString().trim();
        if (ValidationUtils.isBlank(content) || currentChat == null) {
            return;
        }
        chatRepository.sendTextMessage(currentChat, content, new RepositoryCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean data) {
                edtMessage.setText("");
                fetchSmartReplies();
            }

            @Override
            public void onError(String message) {
                UiUtils.toast(ChatActivity.this, message);
            }
        });
    }

    private void sendSelectedImage(Uri imageUri) {
        if (imageUri == null || currentChat == null) {
            return;
        }
        findViewById(R.id.progressBar).setVisibility(View.VISIBLE);
        chatRepository.sendImageMessage(currentChat, imageUri, new RepositoryCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean data) {
                findViewById(R.id.progressBar).setVisibility(View.GONE);
            }

            @Override
            public void onError(String message) {
                findViewById(R.id.progressBar).setVisibility(View.GONE);
                UiUtils.toast(ChatActivity.this, message);
            }
        });
    }

    private void fetchSmartReplies() {
        if (messages.isEmpty()) {
            return;
        }
        findViewById(R.id.progressBar).setVisibility(View.VISIBLE);
        List<Message> recentMessages = messages.subList(Math.max(0, messages.size() - 8), messages.size());
        aiRepository.getSmartReplies(recentMessages, currentUserName, currentTone,
                new RepositoryCallback<AIReplyResponse>() {
                    @Override
                    public void onSuccess(AIReplyResponse data) {
                        findViewById(R.id.progressBar).setVisibility(View.GONE);
                        suggestions.clear();
                        suggestions.addAll(data.getSuggestions());
                        suggestionAdapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onError(String message) {
                        findViewById(R.id.progressBar).setVisibility(View.GONE);
                        UiUtils.toast(ChatActivity.this, message);
                    }
                });
    }

    private void summarizeConversation() {
        if (messages.isEmpty()) {
            UiUtils.toast(this, "Chưa có nội dung để tóm tắt");
            return;
        }
        findViewById(R.id.progressBar).setVisibility(View.VISIBLE);
        List<Message> recentMessages = messages.subList(Math.max(0, messages.size() - 12), messages.size());
        aiRepository.summarizeMessages(recentMessages, new RepositoryCallback<String>() {
            @Override
            public void onSuccess(String data) {
                findViewById(R.id.progressBar).setVisibility(View.GONE);
                new MaterialAlertDialogBuilder(ChatActivity.this)
                        .setTitle("Tóm tắt hội thoại")
                        .setMessage(data)
                        .setPositiveButton("Đóng", null)
                        .show();
            }

            @Override
            public void onError(String message) {
                findViewById(R.id.progressBar).setVisibility(View.GONE);
                UiUtils.toast(ChatActivity.this, message);
            }
        });
    }

    private void translateMessage(Message message) {
        if (Message.TYPE_TEXT.equals(message.getType()) && !ValidationUtils.isBlank(message.getContent())) {
            aiRepository.translateText(message.getContent(), "Vietnamese", "English",
                    new RepositoryCallback<String>() {
                        @Override
                        public void onSuccess(String data) {
                            message.setTranslatedText(data);
                            messageAdapter.notifyDataSetChanged();
                        }

                        @Override
                        public void onError(String msg) {
                            UiUtils.toast(ChatActivity.this, msg);
                        }
                    });
        }
    }

    private void chooseTone() {
        String[] items = {
                Constants.TONE_POLITE,
                Constants.TONE_FUNNY,
                Constants.TONE_SHORT,
                Constants.TONE_PROFESSIONAL
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle("Chọn phong cách trả lời")
                .setItems(items, (dialog, which) -> {
                    currentTone = items[which];
                    fetchSmartReplies();
                })
                .show();
    }
}
