package com.chat.service;

import com.chat.entity.Message;
import com.chat.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;

    @Transactional
    public Message sendMessage(Long fromUserId, Long toUserId, String content) {
        Message message = Message.builder()
                .fromUserId(fromUserId)
                .toUserId(toUserId)
                .content(content)
                .build();
        return messageRepository.save(message);
    }

    public List<Message> getConversation(Long userId, Long friendId, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return messageRepository.findConversation(userId, friendId, pageable);
    }

    @Transactional
    public void markAsRead(Long fromUserId, Long toUserId) {
        messageRepository.markAsRead(fromUserId, toUserId);
    }

    public long getUnreadCount(Long userId) {
        return messageRepository.countUnread(userId);
    }
}
