// Shared JS for chatroom interactions
window.addEventListener('DOMContentLoaded', function () {
    const messagesDiv = document.getElementById('messages');
    if (messagesDiv) {
        messagesDiv.scrollTop = messagesDiv.scrollHeight;
    }

    // 点击在线用户时预选私聊接收者
    const userItems = document.querySelectorAll('.online-users .user-item');
    const recipientSelect = document.getElementById('recipient');
    const privateInput = document.querySelector('.private-message-input input[name="content"]');
    if (userItems && recipientSelect) {
        userItems.forEach(function (el) {
            el.addEventListener('click', function () {
                // 不响应自己的条目
                if (el.classList.contains('own')) return;
                const username = el.textContent.replace(/\s*\(你\)\s*$/, '').trim();
                if (!username) return;
                // 在 select 中查找 option 并选中
                for (let i = 0; i < recipientSelect.options.length; i++) {
                    if (recipientSelect.options[i].value === username) {
                        recipientSelect.selectedIndex = i;
                        if (privateInput) {
                            privateInput.focus();
                        }
                        break;
                    }
                }
            });
        });
    }

    // 如果页面上有表单被提交后重新加载，保持滚动到最底
    const forms = document.querySelectorAll('form');
    forms.forEach(function (f) {
        f.addEventListener('submit', function () {
            if (messagesDiv) {
                messagesDiv.scrollTop = messagesDiv.scrollHeight;
            }
        });
    });
});
