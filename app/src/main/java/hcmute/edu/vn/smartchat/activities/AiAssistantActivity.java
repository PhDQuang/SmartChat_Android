package hcmute.edu.vn.smartchat.activities;

import android.os.Bundle;
import android.view.View;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

import hcmute.edu.vn.smartchat.R;
import hcmute.edu.vn.smartchat.adapters.ChatbotAdapter;
import hcmute.edu.vn.smartchat.listeners.RepositoryCallback;
import hcmute.edu.vn.smartchat.models.ChatbotMessage;
import hcmute.edu.vn.smartchat.repositories.AIRepository;
import hcmute.edu.vn.smartchat.utils.UiUtils;
import hcmute.edu.vn.smartchat.utils.ValidationUtils;

public class AiAssistantActivity extends AppCompatActivity {
    private final AIRepository aiRepository = new AIRepository();
    private final List<ChatbotMessage> messages = new ArrayList<>();
    private ChatbotAdapter adapter;
    private RecyclerView recyclerView;
    private TextInputEditText edtMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ai_assistant);

        recyclerView = findViewById(R.id.recyclerMessages);
        edtMessage = findViewById(R.id.edtMessage);
        adapter = new ChatbotAdapter(messages);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        messages.add(new ChatbotMessage("assistant", getString(R.string.chatbot_welcome), System.currentTimeMillis()));
        adapter.notifyItemInserted(0);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSend).setOnClickListener(v -> askAssistant());
    }

    private void askAssistant() {
        String prompt = edtMessage.getText() == null ? "" : edtMessage.getText().toString().trim();
        if (ValidationUtils.isBlank(prompt)) {
            return;
        }
        int insertPosition = messages.size();
        messages.add(new ChatbotMessage("user", prompt, System.currentTimeMillis()));
        adapter.notifyItemInserted(insertPosition);
        recyclerView.scrollToPosition(messages.size() - 1);
        edtMessage.setText("");
        findViewById(R.id.progressBar).setVisibility(View.VISIBLE);

        aiRepository.askAssistant(prompt, new RepositoryCallback<String>() {
            @Override
            public void onSuccess(String data) {
                findViewById(R.id.progressBar).setVisibility(View.GONE);
                messages.add(new ChatbotMessage("assistant", data, System.currentTimeMillis()));
                adapter.notifyItemInserted(messages.size() - 1);
                recyclerView.scrollToPosition(messages.size() - 1);
            }

            @Override
            public void onError(String message) {
                findViewById(R.id.progressBar).setVisibility(View.GONE);
                UiUtils.toast(AiAssistantActivity.this, message);
            }
        });
    }
}
