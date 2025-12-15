package org.example.chatroom;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;

@WebServlet("/chatroom")
public class ChatroomServlet extends HttpServlet {
    private ChatRoomManager chatRoomManager = ChatRoomManager.getInstance();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null) {
            response.sendRedirect("login.jsp");
            return;
        }
        String sessionId = session.getId();
        if (!chatRoomManager.isUserOnline(sessionId)) {
            response.sendRedirect("login.jsp");
            return;
        }

        // 更新活动时间
        chatRoomManager.updateSessionActivity(sessionId);

        String username = chatRoomManager.getUsername(sessionId);
        List<ChatRoomManager.ChatMessage> messages = chatRoomManager.getMessages();
        List<String> onlineUsers = chatRoomManager.getOnlineUsers();

        // Build HTML fragments safely (escape user provided content)
        StringBuilder messagesHtml = new StringBuilder();
        for (ChatRoomManager.ChatMessage m : messages) {
            // 黑名单私聊：只有发送者或接收者能看到私聊内容
            if (m.getRecipient() != null) {
                // 若当前用户既不是发送者也不是接收者，跳过
                if (!m.getUsername().equals(username) && !m.getRecipient().equals(username)) {
                    continue;
                }
            }
            String user = escapeHtml(m.getUsername());
            String time = escapeHtml(m.getTimestamp().toString());
            String content = escapeHtml(m.getContent());
            String cls = m.getUsername().equals(username) ? "message own" : "message";
            if (m.getRecipient() != null) {
                // 私聊标识
                String recip = escapeHtml(m.getRecipient());
                messagesHtml.append("<div class=\"message private\">")
                        .append("<span class=\"message-user\">" + user + "</span>")
                        .append(" <span class=\"message-time\">[" + time + "]</span>")
                        .append(" <span class=\"message-private\">(私聊 -> " + recip + ")</span>")
                        .append("<div>" + content + "</div>")
                        .append("</div>");
            } else {
                messagesHtml.append("<div class=\"" + cls + "\">")
                        .append("<span class=\"message-user\">" + user + "</span>")
                        .append(" <span class=\"message-time\">[" + time + "]</span>")
                        .append("<div>" + content + "</div>")
                        .append("</div>");
            }
        }

        StringBuilder onlineHtml = new StringBuilder();
        for (String u : onlineUsers) {
            String esc = escapeHtml(u);
            String own = u.equals(username) ? "own" : "";
            String suffix = u.equals(username) ? " (你)" : "";
            onlineHtml.append("<div class=\"user-item " + own + "\">")
                      .append(esc).append(escapeHtml(suffix)).append("</div>");
        }

        // Build options for recipient select
        StringBuilder recipientOptions = new StringBuilder();
        recipientOptions.append("<option value=\"\">(公共消息)</option>");
        for (String u : onlineUsers) {
            if (u.equals(username)) continue; // 不允许自己作为私聊目标
            recipientOptions.append("<option value=\"").append(escapeHtml(u)).append("\">")
                    .append(escapeHtml(u)).append("</option>");
        }

        // Transfer any session error to request (flash-style)
        String sessionError = null;
        if (session.getAttribute("errorMessage") != null) {
            sessionError = (String) session.getAttribute("errorMessage");
            session.removeAttribute("errorMessage");
        }

        request.setAttribute("username", username);
        request.setAttribute("messagesHtml", messagesHtml.toString());
        request.setAttribute("onlineUsersHtml", onlineHtml.toString());
        request.setAttribute("recipientOptions", recipientOptions.toString());
        request.setAttribute("onlineCount", onlineUsers.size());
        request.setAttribute("sessionError", sessionError);

        RequestDispatcher dispatcher = request.getRequestDispatcher("/chatroom.jsp");
        dispatcher.forward(request, response);
    }

    private String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;");
    }
}
