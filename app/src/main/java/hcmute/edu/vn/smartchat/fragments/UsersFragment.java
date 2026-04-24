package hcmute.edu.vn.smartchat.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import java.util.ArrayList;
import java.util.List;

import hcmute.edu.vn.smartchat.R;
import hcmute.edu.vn.smartchat.activities.ChatActivity;
import hcmute.edu.vn.smartchat.adapters.UserAdapter;
import hcmute.edu.vn.smartchat.listeners.RepositoryCallback;
import hcmute.edu.vn.smartchat.models.Chat;
import hcmute.edu.vn.smartchat.models.User;
import hcmute.edu.vn.smartchat.repositories.ChatRepository;
import hcmute.edu.vn.smartchat.repositories.UserRepository;
import hcmute.edu.vn.smartchat.utils.Constants;
import hcmute.edu.vn.smartchat.utils.UiUtils;

public class UsersFragment extends Fragment {
    private final UserRepository userRepository = new UserRepository();
    private final ChatRepository chatRepository = new ChatRepository();
    private final List<User> users = new ArrayList<>();
    private UserAdapter adapter;
    private SwipeRefreshLayout swipeRefreshLayout;
    private View emptyView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_users, container, false);
        RecyclerView recyclerView = view.findViewById(R.id.recyclerUsers);
        swipeRefreshLayout = view.findViewById(R.id.swipeRefresh);
        emptyView = view.findViewById(R.id.tvEmpty);

        adapter = new UserAdapter(users, false, user -> chatRepository.createOrGetDirectChat(
                user.getUid(), user.getName(), new RepositoryCallback<Chat>() {
                    @Override
                    public void onSuccess(Chat chat) {
                        Intent intent = new Intent(requireContext(), ChatActivity.class);
                        intent.putExtra(Constants.EXTRA_CHAT_ID, chat.getChatId());
                        intent.putExtra(Constants.EXTRA_CHAT_TITLE, chat.getTitle());
                        intent.putExtra(Constants.EXTRA_IS_GROUP, false);
                        startActivity(intent);
                    }

                    @Override
                    public void onError(String message) {
                        UiUtils.snack(view, message);
                    }
                }));

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
        swipeRefreshLayout.setOnRefreshListener(this::observeUsers);
        observeUsers();
        return view;
    }

    private void observeUsers() {
        swipeRefreshLayout.setRefreshing(true);
        userRepository.observeUsers(new RepositoryCallback<List<User>>() {
            @Override
            public void onSuccess(List<User> data) {
                swipeRefreshLayout.setRefreshing(false);
                users.clear();
                users.addAll(data);
                adapter.notifyDataSetChanged();
                emptyView.setVisibility(users.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message) {
                swipeRefreshLayout.setRefreshing(false);
                if (getView() != null) {
                    UiUtils.snack(getView(), message);
                }
            }
        });
    }
}
