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
import hcmute.edu.vn.smartchat.adapters.ChatListAdapter;
import hcmute.edu.vn.smartchat.listeners.RepositoryCallback;
import hcmute.edu.vn.smartchat.models.Chat;
import hcmute.edu.vn.smartchat.repositories.ChatRepository;
import hcmute.edu.vn.smartchat.utils.Constants;
import hcmute.edu.vn.smartchat.utils.UiUtils;

public class ChatListFragment extends Fragment {
    private final ChatRepository chatRepository = new ChatRepository();
    private final List<Chat> chats = new ArrayList<>();
    private ChatListAdapter adapter;
    private SwipeRefreshLayout swipeRefreshLayout;
    private View emptyView;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chat_list, container, false);
        RecyclerView recyclerView = view.findViewById(R.id.recyclerChats);
        swipeRefreshLayout = view.findViewById(R.id.swipeRefresh);
        emptyView = view.findViewById(R.id.tvEmpty);

        adapter = new ChatListAdapter(chats, chat -> {
            Intent intent = new Intent(requireContext(), ChatActivity.class);
            intent.putExtra(Constants.EXTRA_CHAT_ID, chat.getChatId());
            intent.putExtra(Constants.EXTRA_CHAT_TITLE, chat.getTitle());
            intent.putExtra(Constants.EXTRA_IS_GROUP, chat.isGroup());
            startActivity(intent);
        });
        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(adapter);
        swipeRefreshLayout.setOnRefreshListener(this::observeChats);
        observeChats();
        return view;
    }

    private void observeChats() {
        swipeRefreshLayout.setRefreshing(true);
        chatRepository.observeUserChats(new RepositoryCallback<List<Chat>>() {
            @Override
            public void onSuccess(List<Chat> data) {
                swipeRefreshLayout.setRefreshing(false);
                chats.clear();
                chats.addAll(data);
                adapter.notifyDataSetChanged();
                emptyView.setVisibility(chats.isEmpty() ? View.VISIBLE : View.GONE);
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
