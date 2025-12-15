package org.example.chatroom;

import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * 每次请求更新会话的活动时间，帮助检测浏览器关闭等异常下线。
 */
@WebFilter("/*")
public class SessionActivityFilter implements Filter {
    private ChatRoomManager chatRoomManager = ChatRoomManager.getInstance();

    @Override
    public void init(FilterConfig filterConfig) throws ServletException { }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException, ServletException {
        if (request instanceof HttpServletRequest) {
            HttpServletRequest req = (HttpServletRequest) request;
            HttpSession session = req.getSession(false);
            if (session != null) {
                // 只在已登录会话上更新活动时间
                String sessionId = session.getId();
                if (chatRoomManager.isUserOnline(sessionId)) {
                    chatRoomManager.updateSessionActivity(sessionId);
                }
            }
        }
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() { }
}

