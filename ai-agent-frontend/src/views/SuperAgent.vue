<template>
  <div class="super-agent-page">
    <div class="bg-effects">
      <div class="orb orb-1"></div>
      <div class="orb orb-2"></div>
      <div class="grid-overlay"></div>
    </div>

    <header class="header">
      <button class="back-button" @click="goBack">
        <span class="back-icon">←</span> 返回
      </button>
      <div class="header-center">
        <h1 class="title">AI 超级智能体</h1>
        <span class="badge">Manus · 自主规划</span>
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
        ai-type="super"
        placeholder="描述你的问题，智能体将自主规划并调用工具..."
        input-hint="Enter 发送 · 智能体需搜索/分析，通常需 1-3 分钟，请耐心等待"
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
import { chatWithManus } from '../api'

useHead({
  title: 'AI超级智能体 - 鱼皮AI超级智能体应用平台',
  meta: [
    { name: 'description', content: 'AI超级智能体是全能型AI助手，能自主规划、调用工具，解答各类专业问题' }
  ]
})

const router = useRouter()
const messages = ref([])
const connectionStatus = ref('disconnected')
const loadingPhase = ref('idle')
const progress = ref(0)
const loadingText = ref('AI 正在思考中...')
let eventSource = null
let progressTimer = null
let statusTimer = null

const quickPrompts = [
  '帮我推荐3个西安适合情侣约会的地方',
  '异地恋如何维持感情？给一些具体建议',
  '第一次约会需要注意什么？',
  '如何准备一个有惊喜的表白？'
]

const thinkingTips = [
  '正在理解你的问题...',
  '智能体正在自主规划中...',
  '正在调用搜索与工具...',
  '正在分析并整理信息...',
  '即将生成回答，请稍候...'
]

const statusLabel = computed(() => {
  const map = {
    disconnected: '就绪',
    connecting: '连接中',
    connected: loadingPhase.value === 'thinking' ? '思考中' : '输出中',
    error: '连接异常'
  }
  return map[connectionStatus.value] || '就绪'
})

const addMessage = (content, isUser, type = '') => {
  messages.value.push({ content, isUser, type, time: Date.now() })
}

const startLoadingAnimation = () => {
  progress.value = 5
  let tipIndex = 0
  loadingText.value = thinkingTips[0]

  progressTimer = setInterval(() => {
    if (progress.value < 92) {
      const step = progress.value < 30 ? 2 : progress.value < 70 ? 0.8 : 0.3
      progress.value = Math.min(92, progress.value + step * Math.random())
    }
  }, 600)

  statusTimer = setInterval(() => {
    tipIndex = (tipIndex + 1) % thinkingTips.length
    if (loadingPhase.value === 'thinking') {
      loadingText.value = thinkingTips[tipIndex]
    }
  }, 3500)
}

const stopLoadingAnimation = () => {
  clearInterval(progressTimer)
  clearInterval(statusTimer)
  progress.value = 100
  setTimeout(() => {
    progress.value = 0
    loadingPhase.value = 'idle'
    loadingText.value = 'AI 正在思考中...'
  }, 600)
}

const sendMessage = (message) => {
  addMessage(message, true, 'user-question')

  if (eventSource) eventSource.close()

  const aiMessageIndex = messages.value.length
  addMessage('', false, 'ai-streaming')

  connectionStatus.value = 'connecting'
  loadingPhase.value = 'thinking'
  startLoadingAnimation()

  eventSource = chatWithManus(message, {
    onMessage: (data) => {
      connectionStatus.value = 'connected'
      loadingPhase.value = 'streaming'
      loadingText.value = '正在流式输出回答...'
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
  addMessage(
    '你好！我是 AI 超级智能体 Manus，可以自主规划、搜索信息并调用工具为你解答问题。试试下方快捷提问，或直接输入你的问题。',
    false
  )
})

onBeforeUnmount(() => {
  if (eventSource) eventSource.close()
  clearInterval(progressTimer)
  clearInterval(statusTimer)
})
</script>

<style scoped>
.super-agent-page {
  height: 100vh;
  display: flex;
  flex-direction: column;
  background: #070b1a;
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
  opacity: 0.35;
}

.orb-1 {
  width: 400px;
  height: 400px;
  background: #4f56ff;
  top: -100px;
  right: -100px;
  animation: drift 20s ease infinite;
}

.orb-2 {
  width: 350px;
  height: 350px;
  background: #00f0ff;
  bottom: -80px;
  left: -80px;
  animation: drift 25s ease infinite reverse;
}

.grid-overlay {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(0, 240, 255, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0, 240, 255, 0.04) 1px, transparent 1px);
  background-size: 40px 40px;
}

.header {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  padding: 14px 24px;
  background: rgba(8, 12, 35, 0.85);
  backdrop-filter: blur(12px);
  border-bottom: 1px solid rgba(0, 240, 255, 0.12);
  position: relative;
  z-index: 10;
  flex-shrink: 0;
}

.back-button {
  justify-self: start;
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.12);
  color: rgba(255, 255, 255, 0.8);
  padding: 8px 16px;
  border-radius: 20px;
  cursor: pointer;
  font-size: 14px;
  transition: all 0.25s;
  display: flex;
  align-items: center;
  gap: 4px;
}

.back-button:hover {
  border-color: #00f0ff;
  color: #00f0ff;
  box-shadow: 0 0 15px rgba(0, 240, 255, 0.2);
}

.header-center {
  text-align: center;
}

.title {
  font-size: 20px;
  font-weight: 700;
  margin: 0;
  color: white;
  text-shadow: 0 0 20px rgba(0, 240, 255, 0.4);
}

.badge {
  font-size: 11px;
  color: rgba(0, 240, 255, 0.7);
  letter-spacing: 1px;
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
  border-color: rgba(0, 240, 255, 0.3);
  color: #00f0ff;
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
  50% { transform: translate(30px, 20px); }
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.3; }
}

@media (max-width: 768px) {
  .header { padding: 12px 16px; grid-template-columns: auto 1fr; gap: 8px; }
  .status-pill { display: none; }
  .title { font-size: 17px; }
  .chat-main { padding: 12px; }
}
</style>
