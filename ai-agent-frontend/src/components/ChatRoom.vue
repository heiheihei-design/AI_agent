<template>
  <div class="chat-container" :class="[`theme-${aiType}`, { 'is-loading': isLoading }]">
    <!-- 顶部进度条 -->
    <div v-if="isLoading" class="progress-bar">
      <div class="progress-fill" :style="{ width: progress + '%' }"></div>
      <div class="progress-glow" :style="{ left: progress + '%' }"></div>
    </div>

    <!-- 状态栏 -->
    <div v-if="isLoading" class="status-bar">
      <div class="status-indicator">
        <span class="pulse-dot"></span>
        <span class="status-text">{{ loadingText }}</span>
      </div>
      <div class="thinking-dots">
        <span></span><span></span><span></span>
      </div>
    </div>

    <!-- 聊天记录 -->
    <div class="chat-messages" ref="messagesContainer">
      <div v-if="messages.length <= 1 && quickPrompts.length" class="quick-prompts">
        <p class="prompts-title">✨ 试试这些问题</p>
        <div class="prompts-grid">
          <button
            v-for="(prompt, i) in quickPrompts"
            :key="i"
            class="prompt-chip"
            :disabled="isLoading"
            @click="sendQuickPrompt(prompt)"
          >{{ prompt }}</button>
        </div>
      </div>

      <div v-for="(msg, index) in messages" :key="index" class="message-wrapper">
        <!-- AI 消息 -->
        <div v-if="!msg.isUser" class="message ai-message" :class="[msg.type]">
          <div class="avatar ai-avatar">
            <AiAvatarFallback :type="aiType" />
            <span v-if="isStreamingMessage(index)" class="avatar-ring"></span>
          </div>
          <div class="message-bubble">
            <div v-if="isThinkingMessage(index)" class="thinking-bubble">
              <div class="brain-icon">🧠</div>
              <div class="thinking-lines">
                <span class="line line-1"></span>
                <span class="line line-2"></span>
                <span class="line line-3"></span>
              </div>
              <span class="thinking-label">{{ loadingText }}</span>
            </div>
            <div v-else class="message-content">
              {{ msg.content }}
              <span v-if="isStreamingMessage(index)" class="streaming-cursor"></span>
            </div>
            <div v-if="msg.content || !isThinkingMessage(index)" class="message-time">
              {{ formatTime(msg.time) }}
            </div>
          </div>
        </div>

        <!-- 用户消息 -->
        <div v-else class="message user-message" :class="[msg.type]">
          <div class="message-bubble">
            <div class="message-content">{{ msg.content }}</div>
            <div class="message-time">{{ formatTime(msg.time) }}</div>
          </div>
          <div class="avatar user-avatar">
            <div class="avatar-placeholder">我</div>
          </div>
        </div>
      </div>
    </div>

    <!-- 输入区域 -->
    <div class="chat-input-container">
      <div class="input-glow"></div>
      <div class="chat-input">
        <textarea
          ref="inputRef"
          v-model="inputMessage"
          @keydown.enter.exact.prevent="sendMessage"
          :placeholder="placeholder"
          class="input-box"
          :disabled="isLoading"
          rows="1"
        ></textarea>
        <button
          @click="sendMessage"
          class="send-button"
          :class="{ sending: isLoading }"
          :disabled="isLoading || !inputMessage.trim()"
        >
          <span v-if="!isLoading" class="send-icon">➤</span>
          <span v-else class="send-spinner"></span>
        </button>
      </div>
      <p class="input-hint">{{ inputHint }}</p>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, nextTick, watch } from 'vue'
import AiAvatarFallback from './AiAvatarFallback.vue'

const props = defineProps({
  messages: { type: Array, default: () => [] },
  connectionStatus: { type: String, default: 'disconnected' },
  aiType: { type: String, default: 'default' },
  loadingPhase: { type: String, default: 'idle' },
  progress: { type: Number, default: 0 },
  loadingText: { type: String, default: 'AI 正在思考中...' },
  quickPrompts: { type: Array, default: () => [] },
  placeholder: { type: String, default: '输入你的问题，按 Enter 发送...' },
  inputHint: { type: String, default: 'Enter 发送 · 超级智能体可能需要 1-3 分钟' }
})

const emit = defineEmits(['send-message'])

const inputMessage = ref('')
const messagesContainer = ref(null)
const inputRef = ref(null)

const isLoading = computed(() =>
  props.connectionStatus === 'connecting' || props.connectionStatus === 'connected'
)

const isThinkingMessage = (index) => {
  const msg = props.messages[index]
  return (
    !msg.isUser &&
    index === props.messages.length - 1 &&
    isLoading.value &&
    props.loadingPhase === 'thinking' &&
    !msg.content
  )
}

const isStreamingMessage = (index) => {
  const msg = props.messages[index]
  return (
    !msg.isUser &&
    index === props.messages.length - 1 &&
    isLoading.value &&
    props.loadingPhase === 'streaming'
  )
}

const sendMessage = () => {
  if (!inputMessage.value.trim() || isLoading.value) return
  emit('send-message', inputMessage.value)
  inputMessage.value = ''
}

const sendQuickPrompt = (prompt) => {
  if (isLoading.value) return
  emit('send-message', prompt)
}

const formatTime = (timestamp) => {
  return new Date(timestamp).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' })
}

const scrollToBottom = async () => {
  await nextTick()
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}

watch(() => props.messages.length, scrollToBottom)
watch(() => props.messages.map(m => m.content).join(''), scrollToBottom)
watch(() => props.loadingPhase, scrollToBottom)

onMounted(scrollToBottom)
</script>

<style scoped>
.chat-container {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  border-radius: 20px;
  overflow: hidden;
  position: relative;
  backdrop-filter: blur(20px);
  border: 1px solid rgba(255, 255, 255, 0.12);
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.35);
}

.theme-love {
  background: linear-gradient(145deg, rgba(30, 10, 20, 0.92), rgba(50, 15, 30, 0.88));
}

.theme-super {
  background: linear-gradient(145deg, rgba(8, 12, 35, 0.94), rgba(15, 20, 50, 0.9));
}

.theme-love::before,
.theme-super::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.03) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.03) 1px, transparent 1px);
  background-size: 30px 30px;
  pointer-events: none;
}

/* 进度条 */
.progress-bar {
  position: relative;
  height: 3px;
  background: rgba(255, 255, 255, 0.08);
  z-index: 10;
  flex-shrink: 0;
}

.progress-fill {
  height: 100%;
  transition: width 0.4s ease;
  border-radius: 0 2px 2px 0;
}

.theme-love .progress-fill {
  background: linear-gradient(90deg, #ff6b8b, #ff9a6c, #ff6b8b);
  background-size: 200% 100%;
  animation: shimmer 2s linear infinite;
}

.theme-super .progress-fill {
  background: linear-gradient(90deg, #00f0ff, #7b61ff, #00f0ff);
  background-size: 200% 100%;
  animation: shimmer 2s linear infinite;
}

.progress-glow {
  position: absolute;
  top: -4px;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  transform: translateX(-50%);
  transition: left 0.4s ease;
}

.theme-love .progress-glow {
  background: #ff6b8b;
  box-shadow: 0 0 12px #ff6b8b, 0 0 24px #ff6b8b;
}

.theme-super .progress-glow {
  background: #00f0ff;
  box-shadow: 0 0 12px #00f0ff, 0 0 24px #00f0ff;
}

/* 状态栏 */
.status-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 20px;
  background: rgba(0, 0, 0, 0.25);
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  flex-shrink: 0;
}

.status-indicator {
  display: flex;
  align-items: center;
  gap: 10px;
}

.pulse-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  animation: pulse 1.5s ease infinite;
}

.theme-love .pulse-dot { background: #ff6b8b; box-shadow: 0 0 8px #ff6b8b; }
.theme-super .pulse-dot { background: #00f0ff; box-shadow: 0 0 8px #00f0ff; }

.status-text {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.75);
  letter-spacing: 0.5px;
}

.thinking-dots span {
  display: inline-block;
  width: 6px;
  height: 6px;
  margin-left: 4px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.4);
  animation: bounce 1.4s ease infinite;
}

.thinking-dots span:nth-child(2) { animation-delay: 0.2s; }
.thinking-dots span:nth-child(3) { animation-delay: 0.4s; }

/* 快捷提问 */
.quick-prompts {
  padding: 8px 4px 20px;
}

.prompts-title {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.5);
  margin-bottom: 12px;
  text-align: center;
}

.prompts-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: center;
}

.prompt-chip {
  padding: 10px 16px;
  border-radius: 20px;
  border: 1px solid rgba(255, 255, 255, 0.15);
  background: rgba(255, 255, 255, 0.06);
  color: rgba(255, 255, 255, 0.85);
  font-size: 13px;
  cursor: pointer;
  transition: all 0.25s;
}

.theme-love .prompt-chip:hover:not(:disabled) {
  border-color: #ff6b8b;
  background: rgba(255, 107, 139, 0.15);
  box-shadow: 0 0 15px rgba(255, 107, 139, 0.3);
}

.theme-super .prompt-chip:hover:not(:disabled) {
  border-color: #00f0ff;
  background: rgba(0, 240, 255, 0.1);
  box-shadow: 0 0 15px rgba(0, 240, 255, 0.25);
}

.prompt-chip:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

/* 消息区 */
.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  min-height: 0;
  position: relative;
  z-index: 1;
}

.message-wrapper {
  margin-bottom: 18px;
  animation: slideUp 0.35s ease;
}

.message {
  display: flex;
  align-items: flex-start;
  max-width: 88%;
}

.user-message {
  margin-left: auto;
}

.ai-message {
  margin-right: auto;
}

.avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  flex-shrink: 0;
  position: relative;
}

.ai-avatar { margin-right: 12px; }
.user-avatar { margin-left: 12px; }

.avatar-ring {
  position: absolute;
  inset: -3px;
  border-radius: 50%;
  border: 2px solid transparent;
  animation: spin 2s linear infinite;
}

.theme-love .avatar-ring {
  border-top-color: #ff6b8b;
  border-right-color: rgba(255, 107, 139, 0.3);
}

.theme-super .avatar-ring {
  border-top-color: #00f0ff;
  border-right-color: rgba(0, 240, 255, 0.3);
}

.avatar-placeholder {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  font-weight: bold;
  font-size: 14px;
  color: white;
}

.theme-love .avatar-placeholder {
  background: linear-gradient(135deg, #ff6b8b, #ff4081);
}

.theme-super .avatar-placeholder {
  background: linear-gradient(135deg, #3f51b5, #00f0ff);
}

.message-bubble {
  padding: 14px 18px;
  border-radius: 18px;
  word-wrap: break-word;
  min-width: 80px;
}

.theme-love .user-message .message-bubble {
  background: linear-gradient(135deg, #ff6b8b, #ff4081);
  color: white;
  border-bottom-right-radius: 4px;
  box-shadow: 0 4px 20px rgba(255, 107, 139, 0.35);
}

.theme-super .user-message .message-bubble {
  background: linear-gradient(135deg, #4f56ff, #00b2ff);
  color: white;
  border-bottom-right-radius: 4px;
  box-shadow: 0 4px 20px rgba(79, 86, 255, 0.35);
}

.theme-love .ai-message .message-bubble {
  background: rgba(255, 255, 255, 0.08);
  border: 1px solid rgba(255, 107, 139, 0.2);
  color: rgba(255, 255, 255, 0.92);
  border-bottom-left-radius: 4px;
}

.theme-super .ai-message .message-bubble {
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(0, 240, 255, 0.15);
  color: rgba(255, 255, 255, 0.92);
  border-bottom-left-radius: 4px;
}

.message-content {
  font-size: 15px;
  line-height: 1.7;
  white-space: pre-wrap;
  text-align: left;
}

.message-time {
  font-size: 11px;
  opacity: 0.45;
  margin-top: 6px;
  text-align: right;
}

/* 思考动画气泡 */
.thinking-bubble {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 4px 0;
}

.brain-icon {
  font-size: 22px;
  animation: float 2s ease infinite;
}

.thinking-lines {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.thinking-lines .line {
  display: block;
  height: 4px;
  border-radius: 2px;
  background: rgba(255, 255, 255, 0.15);
  animation: lineGrow 1.2s ease infinite;
}

.line-1 { width: 60px; }
.line-2 { width: 90px; animation-delay: 0.2s; }
.line-3 { width: 45px; animation-delay: 0.4s; }

.thinking-label {
  font-size: 12px;
  color: rgba(255, 255, 255, 0.5);
  margin-left: 4px;
}

.streaming-cursor {
  display: inline-block;
  width: 2px;
  height: 1em;
  margin-left: 2px;
  vertical-align: text-bottom;
  animation: blink 0.8s step-end infinite;
}

.theme-love .streaming-cursor { background: #ff6b8b; }
.theme-super .streaming-cursor { background: #00f0ff; }

/* 输入区 */
.chat-input-container {
  flex-shrink: 0;
  padding: 16px 20px 12px;
  background: rgba(0, 0, 0, 0.3);
  border-top: 1px solid rgba(255, 255, 255, 0.08);
  position: relative;
  z-index: 2;
}

.input-glow {
  position: absolute;
  top: 0;
  left: 20%;
  right: 20%;
  height: 1px;
  opacity: 0.6;
}

.theme-love .input-glow {
  background: linear-gradient(90deg, transparent, #ff6b8b, transparent);
}

.theme-super .input-glow {
  background: linear-gradient(90deg, transparent, #00f0ff, transparent);
}

.chat-input {
  display: flex;
  align-items: flex-end;
  gap: 12px;
}

.input-box {
  flex: 1;
  border: 1px solid rgba(255, 255, 255, 0.15);
  border-radius: 16px;
  padding: 12px 18px;
  font-size: 15px;
  resize: none;
  outline: none;
  background: rgba(255, 255, 255, 0.06);
  color: rgba(255, 255, 255, 0.9);
  transition: all 0.3s;
  max-height: 120px;
  line-height: 1.5;
  font-family: inherit;
}

.input-box::placeholder {
  color: rgba(255, 255, 255, 0.35);
}

.theme-love .input-box:focus {
  border-color: #ff6b8b;
  box-shadow: 0 0 20px rgba(255, 107, 139, 0.2);
}

.theme-super .input-box:focus {
  border-color: #00f0ff;
  box-shadow: 0 0 20px rgba(0, 240, 255, 0.15);
}

.input-box:disabled {
  opacity: 0.5;
}

.send-button {
  width: 48px;
  height: 48px;
  border: none;
  border-radius: 50%;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.3s;
  flex-shrink: 0;
}

.theme-love .send-button {
  background: linear-gradient(135deg, #ff6b8b, #ff4081);
  box-shadow: 0 4px 20px rgba(255, 107, 139, 0.4);
}

.theme-super .send-button {
  background: linear-gradient(135deg, #4f56ff, #00b2ff);
  box-shadow: 0 4px 20px rgba(79, 86, 255, 0.4);
}

.send-button:hover:not(:disabled) {
  transform: scale(1.08);
}

.send-button:disabled {
  opacity: 0.4;
  cursor: not-allowed;
  transform: none;
}

.send-icon {
  color: white;
  font-size: 18px;
}

.send-spinner {
  width: 20px;
  height: 20px;
  border: 2px solid rgba(255, 255, 255, 0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

.input-hint {
  font-size: 11px;
  color: rgba(255, 255, 255, 0.3);
  text-align: center;
  margin: 8px 0 0;
}

.ai-error .message-bubble {
  border-color: rgba(255, 80, 80, 0.4) !important;
  background: rgba(255, 80, 80, 0.1) !important;
}

@keyframes shimmer {
  0% { background-position: 200% 0; }
  100% { background-position: -200% 0; }
}

@keyframes pulse {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.5; transform: scale(0.8); }
}

@keyframes bounce {
  0%, 80%, 100% { transform: translateY(0); }
  40% { transform: translateY(-6px); }
}

@keyframes blink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0; }
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

@keyframes slideUp {
  from { opacity: 0; transform: translateY(12px); }
  to { opacity: 1; transform: translateY(0); }
}

@keyframes float {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-4px); }
}

@keyframes lineGrow {
  0%, 100% { opacity: 0.3; transform: scaleX(0.6); }
  50% { opacity: 1; transform: scaleX(1); }
}

@media (max-width: 768px) {
  .chat-messages { padding: 14px; }
  .message { max-width: 95%; }
  .prompt-chip { font-size: 12px; padding: 8px 12px; }
}
</style>
