package hcmute.edu.vn.smartchat.activities;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

import hcmute.edu.vn.smartchat.R;
import hcmute.edu.vn.smartchat.adapters.UserAdapter;
import hcmute.edu.vn.smartchat.listeners.RepositoryCallback;
import hcmute.edu.vn.smartchat.models.Chat;
import hcmute.edu.vn.smartchat.models.User;
import hcmute.edu.vn.smartchat.repositories.ChatRepository;
import hcmute.edu.vn.smartchat.repositories.UserRepository;
import hcmute.edu.vn.smartchat.utils.Constants;
import hcmute.edu.vn.smartchat.utils.UiUtils;
import hcmute.edu.vn.smartchat.utils.ValidationUtils;

public class GroupCreateActivity extends AppCompatActivity {
    private final UserRepository userRepository = new UserRepository();
    private final ChatRepository chatRepository = new ChatRepository();
    private final List<User> users = new ArrayList<>();
    private UserAdapter adapter;
    private TextInputEditText edtGroupName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_group_create);

        edtGroupName = findViewById(R.id.edtGroupName);
        RecyclerView recyclerView = findViewById(R.id.recyclerUsers);
        adapter = new UserAdapter(users, true, null);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        findViewById(R.id.btnCreateGroup).setOnClickListener(v -> createGroup());
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        observeUsers();
    }

    private void observeUsers() {
        userRepository.observeUsers(new RepositoryCallback<List<User>>() {
            @Override
            public void onSuccess(List<User> data) {
                users.clear();
                users.addAll(data);
                adapter.notifyDataSetChanged();
            }

            @Override
            public void onError(String message) {
                UiUtils.toast(GroupCreateActivity.this, message);
            }
        });
    }

    private void createGroup() {
        String groupName = edtGroupName.getText() == null ? "" : edtGroupName.getText().toString().trim();
        if (ValidationUtils.isBlank(groupName)) {
            UiUtils.toast(this, "Nhập tên nhóm");
            return;
        }
        List<String> selected = new ArrayList<>(adapter.getSelectedUserIds());
        if (selected.isEmpty()) {
            UiUtils.toast(this, "Chọn ít nhất một thành viên");
            return;
        }
        chatRepository.createGroupChat(groupName, selected, new RepositoryCallback<Chat>() {
            @Override
            public void onSuccess(Chat chat) {
                Intent intent = new Intent(GroupCreateActivity.this, ChatActivity.class);
                intent.putExtra(Constants.EXTRA_CHAT_ID, chat.getChatId());
                intent.putExtra(Constants.EXTRA_CHAT_TITLE, chat.getTitle());
                intent.putExtra(Constants.EXTRA_IS_GROUP, true);
                startActivity(intent);
                finish();
            }

            @Override
            public void onError(String message) {
                UiUtils.toast(GroupCreateActivity.this, message);
            }
        });
    }
}
