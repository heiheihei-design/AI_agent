<template>
  <div class="love-master-page">
    <div class="bg-effects">
      <div class="orb orb-1"></div>
      <div class="orb orb-2"></div>
      <div class="heart-float">💕</div>
    </div>

    <header class="header">
      <button class="back-button" @click="goBack">
        <span>←</span> 返回
      </button>
      <div class="header-center">
        <h1 class="title">AI 恋爱大师</h1>
        <span class="chat-id">{{ chatId }}</span>
      </div>
      <div class="status-pill" :class="connectionStatus">
        <span class="status-dot"></span>
        {{ statusLabel }}
      </div>
    </header>

    <main class="chat-main">
      <ChatRoom
        :messages="messages"
        :connection-status="connectionStatus"
        :loading-phase="loadingPhase"
        :progress="progress"
        :loading-text="loadingText"
        :quick-prompts="quickPrompts"
        ai-type="love"
        placeholder="倾诉你的恋爱烦恼，我来帮你分析..."
        input-hint="Enter 发送 · 支持多轮对话记忆"
        @send-message="sendMessage"
      />
    </main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { useRouter } from 'vue-router'
import { useHead } from '@vueuse/head'
import ChatRoom from '../components/ChatRoom.vue'
import { chatWithLoveApp } from '../api'

useHead({
  title: 'AI恋爱大师 - 鱼皮AI超级智能体应用平台',
  meta: [
    { name: 'description', content: 'AI恋爱大师是专业情感顾问，帮你解答恋爱问题，提供情感建议' }
  ]
})

const router = useRouter()
const messages = ref([])
const chatId = ref('')
const connectionStatus = ref('disconnected')
const loadingPhase = ref('idle')
const progress = ref(0)
const loadingText = ref('恋爱大师正在思考...')
let eventSource = null
let progressTimer = null

const quickPrompts = [
  '暗恋一个人不敢表白怎么办？',
  '和男朋友经常吵架怎么改善？',
  '异地恋怎么维持感情？',
  '分手后走不出来怎么办？'
]

const statusLabel = computed(() => {
  const map = {
    disconnected: '在线',
    connecting: '思考中',
    connected: '回复中',
    error: '异常'
  }
  return map[connectionStatus.value] || '在线'
})

const generateChatId = () => 'love_' + Math.random().toString(36).substring(2, 10)

const addMessage = (content, isUser, type = '') => {
  messages.value.push({ content, isUser, type, time: Date.now() })
}

const startLoadingAnimation = () => {
  progress.value = 10
  progressTimer = setInterval(() => {
    if (progress.value < 90) {
      progress.value = Math.min(90, progress.value + Math.random() * 8)
    }
  }, 300)
}

const stopLoadingAnimation = () => {
  clearInterval(progressTimer)
  progress.value = 100
  setTimeout(() => {
    progress.value = 0
    loadingPhase.value = 'idle'
  }, 500)
}

const sendMessage = (message) => {
  addMessage(message, true)

  if (eventSource) eventSource.close()

  const aiMessageIndex = messages.value.length
  addMessage('', false, 'ai-streaming')

  connectionStatus.value = 'connecting'
  loadingPhase.value = 'thinking'
  loadingText.value = '恋爱大师正在思考...'
  startLoadingAnimation()

  eventSource = chatWithLoveApp(message, chatId.value, {
    onMessage: (data) => {
      connectionStatus.value = 'connected'
      loadingPhase.value = 'streaming'
      loadingText.value = '正在回复...'
      if (aiMessageIndex < messages.value.length) {
        messages.value[aiMessageIndex].content += data
      }
    },
    onComplete: () => {
      connectionStatus.value = 'disconnected'
      stopLoadingAnimation()
      eventSource = null
    },
    onError: (error) => {
      console.error('SSE Error:', error)
      connectionStatus.value = 'error'
      stopLoadingAnimation()
      if (aiMessageIndex < messages.value.length && !messages.value[aiMessageIndex].content) {
        messages.value[aiMessageIndex].content =
          '连接失败，请确认后端服务已启动（端口 8123）后重试。'
        messages.value[aiMessageIndex].type = 'ai-error'
      }
      eventSource = null
    }
  })
}

const goBack = () => router.push('/')

onMounted(() => {
  chatId.value = generateChatId()
  addMessage(
    '欢迎来到 AI 恋爱大师 ❤️ 我是你的专属情感顾问，无论单身、恋爱还是已婚，都可以向我倾诉。试试下方快捷提问吧！',
    false
  )
})

onBeforeUnmount(() => {
  if (eventSource) eventSource.close()
  clearInterval(progressTimer)
})
</script>

<style scoped>
.love-master-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #1a0a12;
  overflow: hidden;
  position: relative;
}

.bg-effects {
  position: absolute;
  inset: 0;
  pointer-events: none;
  overflow: hidden;
}

.orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(80px);
  opacity: 0.3;
}

.orb-1 {
  width: 350px;
  height: 350px;
  background: #ff6b8b;
  top: -80px;
  left: -80px;
  animation: drift 18s ease infinite;
}

.orb-2 {
  width: 300px;
  height: 300px;
  background: #ff4081;
  bottom: -60px;
  right: -60px;
  animation: drift 22s ease infinite reverse;
}

.heart-float {
  position: absolute;
  top: 20%;
  right: 10%;
  font-size: 40px;
  opacity: 0.15;
  animation: float 4s ease infinite;
}

.header {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  padding: 14px 24px;
  background: rgba(30, 10, 20, 0.85);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(255, 107, 139, 0.2);
  position: relative;
  z-index: 10;
  flex-shrink: 0;
}

.back-button {
  justify-self: start;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 107, 139, 0.25);
  color: rgba(255, 255, 255, 0.8);
  padding: 8px 16px;
  border-radius: 20px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.25s;
}

.back-button:hover {
  border-color: #ff6b8b;
  color: #ff6b8b;
  box-shadow: 0 0 15px rgba(255, 107, 139, 0.25);
}

.header-center { text-align: center; }

.title {
  font-size: 20px;
  font-weight: 700;
  margin: 0;
  color: white;
  text-shadow: 0 0 20px rgba(255, 107, 139, 0.4);
}

.chat-id {
  font-size: 11px;
  color: rgba(255, 107, 139, 0.6);
}

.status-pill {
  justify-self: end;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 14px;
  border-radius: 20px;
  font-size: 12px;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.1);
  color: rgba(255, 255, 255, 0.6);
}

.status-pill.connecting,
.status-pill.connected {
  border-color: rgba(255, 107, 139, 0.4);
  color: #ff6b8b;
}

.status-pill.error {
  border-color: rgba(255, 80, 80, 0.4);
  color: #ff6b6b;
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
}

.connecting .status-dot,
.connected .status-dot {
  animation: pulse 1.5s ease infinite;
}

.chat-main {
  flex: 1;
  min-height: 0;
  padding: 16px 20px 20px;
  position: relative;
  z-index: 5;
}

@keyframes drift {
  0%, 100% { transform: translate(0, 0); }
  50% { transform: translate(25px, 15px); }
}

@keyframes float {
  0%, 100% { transform: translateY(0) rotate(0deg); }
  50% { transform: translateY(-15px) rotate(10deg); }
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.3; }
}

@media (max-width: 768px) {
  .header { padding: 12px 16px; }
  .status-pill, .chat-id { display: none; }
  .title { font-size: 17px; }
  .chat-main { padding: 12px; }
}
</style>
