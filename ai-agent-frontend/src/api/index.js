// 开发环境通过 Vite 代理，生产环境通过 Nginx 反向代理
const API_BASE_URL = '/api'

/**
 * 封装 SSE 连接
 * @param {string} url - 接口路径（不含 baseURL）
 * @param {object} params - 查询参数
 * @param {object} callbacks - { onMessage, onError, onComplete }
 * @returns {EventSource}
 */
export const connectSSE = (url, params, callbacks = {}) => {
  const { onMessage, onError, onComplete } = callbacks

  const queryString = Object.keys(params)
    .filter(key => params[key] !== undefined && params[key] !== null)
    .map(key => `${encodeURIComponent(key)}=${encodeURIComponent(params[key])}`)
    .join('&')

  const fullUrl = `${API_BASE_URL}${url}${queryString ? `?${queryString}` : ''}`
  const eventSource = new EventSource(fullUrl)
  let completed = false

  const finish = () => {
    if (completed) return
    completed = true
    eventSource.close()
    if (onComplete) onComplete()
  }

  const handleData = (data) => {
    if (!data || data === '[DONE]') {
      finish()
      return
    }
    if (onMessage) onMessage(data)
  }

  // 默认及命名 message 事件
  eventSource.onmessage = (event) => {
    handleData(event.data)
  }

  // 服务端自定义 error 事件（Manus 错误信息）
  eventSource.addEventListener('error', (event) => {
    if (event.data) {
      handleData(event.data)
    }
  })

  eventSource.onerror = () => {
    if (completed) return

    // 连接正常关闭时 readyState 为 CLOSED
    if (eventSource.readyState === EventSource.CLOSED) {
      finish()
      return
    }

    completed = true
    eventSource.close()
    if (onError) onError(new Error('SSE 连接异常'))
  }

  return eventSource
}

// AI 恋爱大师聊天（使用 SseEmitter 接口，兼容性更好）
export const chatWithLoveApp = (message, chatId, callbacks) => {
  return connectSSE('/ai/love_app/chat/sse_emitter', { message, chatId }, callbacks)
}

// AI 超级智能体聊天
export const chatWithManus = (message, callbacks) => {
  return connectSSE('/ai/manus/chat', { message }, callbacks)
}

// 健康检查
export const healthCheck = () => {
  return fetch(`${API_BASE_URL}/health`).then(res => res.text())
}

export default {
  chatWithLoveApp,
  chatWithManus,
  healthCheck
}
