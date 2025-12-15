package org.example.chatroom;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

/**
 * 聊天室数据管理类
 * 使用内存存储用户和消息信息
 */
public class ChatRoomManager {
    // 单例模式确保全局只有一个实例
    private static ChatRoomManager instance = new ChatRoomManager();
    
    // 存储用户信息，包含用户名和密码
    private final Map<String, UserInfo> users = new ConcurrentHashMap<>();

    // 存储在线用户 session ID 和会话信息的映射（包含用户名和最近活动时间）
    private final Map<String, UserSessionInfo> onlineUsers = new ConcurrentHashMap<>();

    // 存储聊天消息的历史记录（线程安全）
    private final List<ChatMessage> messages = new CopyOnWriteArrayList<>();

    // 定时器：清理长时间未活动的会话（比如用户关闭浏览器未能触发 logout）
    private final ScheduledExecutorService cleaner = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "chatroom-cleaner");
        t.setDaemon(true);
        return t;
    });

    // 私有构造函数防止外部实例化
    private ChatRoomManager() {
        // 启动定时清理器：每 30 秒检查一次，清理超过 120 秒未活动的会话
        cleaner.scheduleAtFixedRate(() -> {
            try {
                cleanupStaleSessions(120_000L); // 120 seconds
            } catch (Throwable t) {
                t.printStackTrace();
            }
        }, 30, 30, TimeUnit.SECONDS);
    }

    /**
     * 获取单例实例
     * @return ChatRoomManager实例
     */
    public static ChatRoomManager getInstance() {
        return instance;
    }
    
    /**
     * 用户注册
     * @param username 用户名
     * @param password 密码
     * @return 是否注册成功
     */
    public boolean register(String username, String password) {
        // 检查用户名是否已存在
        if (users.containsKey(username)) {
            return false;
        }
        
        // 添加新用户
        users.put(username, new UserInfo(username, password));
        return true;
    }
    
    /**
     * 用户登录验证
     * @param username 用户名
     * @param password 密码
     * @return 是否验证成功
     */
    public boolean authenticate(String username, String password) {
        UserInfo user = users.get(username);
        if (user != null && user.getPassword().equals(password)) {
            return true;
        }
        return false;
    }
    
    /**
     * 用户上线
     * @param sessionId 用户的session ID
     * @param username 用户名
     */
    public void userOnline(String sessionId, String username) {
        onlineUsers.put(sessionId, new UserSessionInfo(username, System.currentTimeMillis()));
    }
    
    /**
     * 用户下线
     * @param sessionId 用户的session ID
     */
    public void userOffline(String sessionId) {
        onlineUsers.remove(sessionId);
    }
    
    /**
     * 更新会话活动时间（用于检测浏览器关闭或断线）
     * @param sessionId 会话ID
     */
    public void updateSessionActivity(String sessionId) {
        UserSessionInfo info = onlineUsers.get(sessionId);
        if (info != null) {
            info.setLastActiveMillis(System.currentTimeMillis());
        }
    }

    /**
     * 检查用户是否已在线
     * @param sessionId 用户的session ID
     * @return 是否已在线
     */
    public boolean isUserOnline(String sessionId) {
        return onlineUsers.containsKey(sessionId);
    }
    
    /**
     * 获取用户名
     * @param sessionId 用户的session ID
     * @return 用户名
     */
    public String getUsername(String sessionId) {
        UserSessionInfo info = onlineUsers.get(sessionId);
        return info == null ? null : info.getUsername();
    }
    
    /**
     * 发送公共消息
     * @param sessionId 发送者的session ID
     * @param content 消息内容
     */
    public void sendMessage(String sessionId, String content) {
        String username = getUsername(sessionId);
        if (username != null) {
            ChatMessage message = new ChatMessage(username, content, null, LocalDateTime.now());
            messages.add(message);
            
            // 只保留最新的100条消息
            if (messages.size() > 100) {
                // CopyOnWriteArrayList 不支持 remove(0) efficiently, but list is small; just remove in synchronized block
                synchronized (messages) {
                    while (messages.size() > 100) {
                        messages.remove(0);
                    }
                }
            }
        }
    }

    /**
     * 发送私聊消息
     * @param sessionId 发送者session ID
     * @param recipient 接收者用户名
     * @param content 消息内容
     */
    public void sendPrivateMessage(String sessionId, String recipient, String content) {
        String username = getUsername(sessionId);
        if (username != null && recipient != null && !recipient.trim().isEmpty()) {
            ChatMessage message = new ChatMessage(username, content, recipient, LocalDateTime.now());
            messages.add(message);
            if (messages.size() > 100) {
                synchronized (messages) {
                    while (messages.size() > 100) {
                        messages.remove(0);
                    }
                }
            }
        }
    }

    /**
     * 获取所有在线用户（去重后的用户名列表）
     * @return 在线用户名列表
     */
    public List<String> getOnlineUsers() {
        Set<String> set = new LinkedHashSet<>();
        // 保持插入顺序
        for (UserSessionInfo info : onlineUsers.values()) {
            set.add(info.getUsername());
        }
        return new ArrayList<>(set);
    }
    
    /**
     * 获取聊天历史消息
     * @return 消息列表
     */
    public List<ChatMessage> getMessages() {
        return new ArrayList<>(messages);
    }
    
    /**
     * 清理超过指定空闲时间的会话（由定时器调用）
     * @param maxIdleMillis 最大允许的空闲时间（毫秒）
     */
    private void cleanupStaleSessions(long maxIdleMillis) {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, UserSessionInfo> e : new ArrayList<>(onlineUsers.entrySet())) {
            if (now - e.getValue().getLastActiveMillis() > maxIdleMillis) {
                onlineUsers.remove(e.getKey());
            }
        }
    }

    /**
     * 用户信息内部类
     */
    public static class UserInfo {
        private String username;
        private String password;
        
        public UserInfo(String username, String password) {
            this.username = username;
            this.password = password;
        }
        
        // Getters
        public String getUsername() { return username; }
        public String getPassword() { return password; }
    }
    
    /**
     * 会话信息（包含用户名与最近活动时间）
     */
    private static class UserSessionInfo {
        private final String username;
        private volatile long lastActiveMillis;

        public UserSessionInfo(String username, long lastActiveMillis) {
            this.username = username;
            this.lastActiveMillis = lastActiveMillis;
        }

        public String getUsername() { return username; }
        public long getLastActiveMillis() { return lastActiveMillis; }
        public void setLastActiveMillis(long t) { this.lastActiveMillis = t; }
    }

    /**
     * 聊天消息内部类
     */
    public static class ChatMessage {
        private String username;
        private String content;
        private String recipient; // null 表示公共消息，否则表示私聊接收者用户名
        private LocalDateTime timestamp;
        
        public ChatMessage(String username, String content, String recipient, LocalDateTime timestamp) {
            this.username = username;
            this.content = content;
            this.recipient = recipient;
            this.timestamp = timestamp;
        }
        
        // Getters
        public String getUsername() { return username; }
        public String getContent() { return content; }
        public LocalDateTime getTimestamp() { return timestamp; }
        public String getRecipient() { return recipient; }

        @Override
        public String toString() {
            if (recipient == null) {
                return "[" + timestamp.toString() + "] " + username + ": " + content;
            } else {
                return "[" + timestamp.toString() + "] " + username + " -> " + recipient + " (私聊): " + content;
            }
        }
    }
}

