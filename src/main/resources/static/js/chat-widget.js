document.addEventListener("DOMContentLoaded", function () {
    console.log("🔵 Chat Widget: DOMContentLoaded fired");

    const widgetButton = document.getElementById("ai-widget-button");
    const widgetBox = document.getElementById("ai-widget-box");
    const sendBtn = document.getElementById("ai-send-btn");
    const messageInput = document.getElementById("ai-input");
    const chatBody = document.getElementById("ai-chat-body");
    const clearBtn = document.getElementById("ai-clear-btn");
    const closeBtn = document.getElementById("ai-close-btn");

    if (!widgetButton || !widgetBox || !sendBtn || !messageInput || !chatBody) {
        console.error("❌ Chat widget: Missing elements!");
        return;
    }

    console.log("✅ Chat widget initialized successfully!");

    // Session ID management - Sử dụng sessionStorage (mất khi tắt tab/trình duyệt)
    function getOrCreateSessionId() {
        let sessionId = sessionStorage.getItem('chatSessionId');
        if (!sessionId) {
            sessionId = 'session_' + Date.now() + '_' + Math.random().toString(36).substr(2, 9);
            sessionStorage.setItem('chatSessionId', sessionId);
        }
        return sessionId;
    }

    // Get userId from meta tag if available (set by Thymeleaf)
    function getUserId() {
        const userIdMeta = document.querySelector('meta[name="user-id"]');
        return userIdMeta ? userIdMeta.getAttribute('content') : null;
    }

    const sessionId = getOrCreateSessionId();
    console.log("📌 Chat Session ID:", sessionId);

    // Toggle ẩn/hiện chatbox
    widgetButton.addEventListener("click", () => {
        console.log("🖱️ Button clicked!");
        widgetBox.classList.toggle("active");
        if (widgetBox.classList.contains('active')) {
            messageInput.focus();
            // Load lịch sử chat khi mở widget
            loadChatHistory();
        }
    });

    // Close button
    if (closeBtn) {
        closeBtn.addEventListener("click", () => {
            widgetBox.classList.remove("active");
        });
    }

    // Clear button
    if (clearBtn) {
        clearBtn.addEventListener("click", () => {
            if (confirm('Bạn chắc chắn muốn xóa lịch sử chat?')) {
                // Xóa lịch sử từ sessionStorage
                sessionStorage.removeItem(`chat_${sessionId}`);
                
                // Xóa từ DB nếu đã login
                fetch(`/pcbuilder/api/chat/history/${sessionId}`, {
                    method: 'DELETE'
                }).then(() => {
                    console.log("✅ Chat history cleared");
                }).catch(err => {
                    console.log("⚠️ Could not clear from DB (might not be logged in):", err);
                });
                
                // Reset UI
                chatBody.innerHTML = `
                    <div class="chat-message assistant">
                        <div class="message-content">
                            Xin chào! 👋 Tôi là AI Assistant của PCBuilder.
                        </div>
                    </div>
                `;
            }
        });
    }

    // Append message to UI
    function appendMessage(role, text, recommendations = null) {
        const messageDiv = document.createElement("div");
        messageDiv.classList.add("chat-message", role);

        const contentDiv = document.createElement("div");
        contentDiv.classList.add("message-content");
        contentDiv.textContent = text;

        messageDiv.appendChild(contentDiv);

        // Add product recommendations if any
        if (recommendations && recommendations.length > 0) {
            const recsDiv = document.createElement('div');
            recsDiv.className = 'recommendations';
            
            recommendations.forEach(product => {
                const productCard = document.createElement('div');
                productCard.className = 'product-card';

                productCard.innerHTML = `
                    <div class="product-card-content" onclick="window.location.href='/pcbuilder/product/${product.productId}'">
                        <img src="${product.mainImageUrl || '/images/placeholder.png'}" alt="${product.productName}" class="product-image">
                        <div class="product-info">
                            <div class="product-name">${product.productName}</div>
                            <div class="product-price">${formatPrice(product.currentPrice)}</div>
                        </div>
                    </div>
                    <button class="add-to-cart-btn" onclick="event.stopPropagation(); addToCart(${product.productId}, '${product.productName.replace(/'/g, "\\'")}')">
                        🛒 Thêm
                    </button>
                `;
                recsDiv.appendChild(productCard);
            });

            messageDiv.appendChild(recsDiv);
        }

        chatBody.appendChild(messageDiv);
        chatBody.scrollTop = chatBody.scrollHeight;
        
        // Lưu lịch sử chat vào sessionStorage
        saveChatToSession(role, text, recommendations);
    }

    // Lưu tin nhắn vào sessionStorage
    function saveChatToSession(role, text, recommendations) {
        if (!getUserId()) return; // Chỉ lưu nếu đã login
        const key = `chat_${sessionId}`;
        let chatHistory = JSON.parse(sessionStorage.getItem(key) || '[]');
        chatHistory.push({
            role: role,
            text: text,
            recommendations: recommendations || [],
            timestamp: new Date().getTime()
        });
        sessionStorage.setItem(key, JSON.stringify(chatHistory));
    }

    // Load lịch sử chat từ sessionStorage
    function loadChatHistory() {
        const key = `chat_${sessionId}`;
        const chatHistory = JSON.parse(sessionStorage.getItem(key) || '[]');
        
        if (chatHistory.length > 0) {
            console.log("📜 Loading chat history:", chatHistory.length, "messages");
            // Xóa message mặc định
            chatBody.innerHTML = '';
            // Render lại tất cả tin nhắn
            chatHistory.forEach(msg => {
                appendMessage(msg.role, msg.text, msg.recommendations);
            });
        }
    }

    function showTypingIndicator() {
        const div = document.createElement("div");
        div.id = "typingIndicator";
        div.className = "chat-message assistant";
        div.innerHTML = `
            <div class="typing-indicator">
                <span class="typing-dot"></span>
                <span class="typing-dot"></span>
                <span class="typing-dot"></span>
            </div>
        `;
        chatBody.appendChild(div);
        chatBody.scrollTop = chatBody.scrollHeight;
    }

    function removeTypingIndicator() {
        const indicator = document.getElementById("typingIndicator");
        if (indicator) indicator.remove();
    }

    function formatPrice(price) {
        if (typeof price === 'number') {
            return new Intl.NumberFormat('vi-VN', {
                style: 'currency',
                currency: 'VND',
                minimumFractionDigits: 0
            }).format(price);
        }
        return price;
    }

    // Send message
    async function sendMessage() {
        const msg = messageInput.value.trim();
        if (msg === "") return;

        appendMessage("user", msg);
        messageInput.value = "";
        sendBtn.disabled = true;

        showTypingIndicator();

        try {
            const userId = getUserId();
            const res = await fetch("/pcbuilder/api/chat/send", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ 
                    message: msg,
                    sessionId: sessionId,
                    userId: userId ? parseInt(userId) : null
                })
            });

            if (!res.ok) {
                throw new Error(`API error: ${res.status}`);
            }

            const data = await res.json();
            removeTypingIndicator();
            
            appendMessage("assistant", data.message || "Không có phản hồi!", data.recommendations);
        } catch (err) {
            console.error("Chat error:", err);
            removeTypingIndicator();
            appendMessage("assistant", "⚠ Xin lỗi, có lỗi xảy ra. Vui lòng thử lại.");
        } finally {
            sendBtn.disabled = false;
        }
    }

    // Add to cart function
    window.addToCart = function(productId, productName) {
        fetch('/pcbuilder/user/cart/add-ajax', {
            method: 'POST',
            headers: {
                'Content-Type': 'application/json'
            },
            body: JSON.stringify({
                productId: productId,
                quantity: 1
            })
        })
        .then(response => {
            if (!response.ok) {
                throw new Error('Không thể thêm vào giỏ hàng');
            }
            return response.json();
        })
        .then(data => {
            if (data.success) {
                showNotification('✅ Đã thêm "' + productName + '" vào giỏ hàng!', 'success');
                // Update cart count if exists
                updateCartCount();
            } else {
                showNotification('❌ ' + data.message, 'error');
            }
        })
        .catch(error => {
            console.error('Error adding to cart:', error);
            showNotification('❌ ' + error.message, 'error');
        });
    };

    // Show notification
    function showNotification(message, type) {
        const notification = document.createElement('div');
        notification.className = 'cart-notification ' + type;
        notification.textContent = message;
        document.body.appendChild(notification);

        // Animate in
        setTimeout(() => notification.classList.add('show'), 10);

        // Remove after 3 seconds
        setTimeout(() => {
            notification.classList.remove('show');
            setTimeout(() => notification.remove(), 300);
        }, 3000);
    }

    // Update cart count
    function updateCartCount() {
        fetch('/pcbuilder/user/cart/count')
            .then(response => response.json())
            .then(data => {
                const cartBadge = document.querySelector('.cart-count');
                if (cartBadge && data.count !== undefined) {
                    cartBadge.textContent = data.count;
                }
            })
            .catch(error => console.error('Error updating cart count:', error));
    }

    // Event listeners
    sendBtn.addEventListener("click", sendMessage);

    messageInput.addEventListener("keypress", function (e) {
        if (e.key === "Enter") {
            e.preventDefault();
            sendMessage();
        }
    });
});

