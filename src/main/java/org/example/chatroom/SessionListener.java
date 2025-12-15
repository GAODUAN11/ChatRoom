package org.example.chatroom;

import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

/**
 * 监听 session 的创建与销毁，session 销毁时把用户从在线列表移除。
 */
@WebListener
public class SessionListener implements HttpSessionListener {
    private ChatRoomManager chatRoomManager = ChatRoomManager.getInstance();

    @Override
    public void sessionCreated(HttpSessionEvent se) {
        // no-op
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent se) {
        if (se != null && se.getSession() != null) {
            String sessionId = se.getSession().getId();
            chatRoomManager.userOffline(sessionId);
        }
    }
}

