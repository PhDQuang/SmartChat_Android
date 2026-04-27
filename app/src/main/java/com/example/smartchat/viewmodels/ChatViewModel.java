package com.example.smartchat.viewmodels;

import androidx.lifecycle.AndroidViewModel;
import android.app.Application;
import com.example.smartchat.repositories.ChatRepository;

public class ChatViewModel extends AndroidViewModel {
    private ChatRepository chatRepository;

    public ChatViewModel(Application application) {
        super(application);
        chatRepository = new ChatRepository(application);
    }

    public void sendMessage(String chatId, String senderId, String text) {
        chatRepository.sendMessage(chatId, senderId, text, "");
    }
    
    public void createChatRoom(String myId, String otherId, ChatRepository.OnChatRoomCreatedListener listener) {
        chatRepository.createChatRoom(myId, otherId, listener);
    }
}
