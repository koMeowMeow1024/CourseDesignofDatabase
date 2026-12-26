<template>
  <div class="ai-wrap">
    <div class="copilot-btn" :class="{ open: panelOpen }">
      <button type="button" class="copilot-main" title="AI 助手" @click="togglePanel">
        <svg viewBox="0 0 24 24" aria-hidden="true">
          <circle cx="8.2" cy="10" r="2.1" />
          <circle cx="15.8" cy="10" r="2.1" />
          <path d="M8 15.2c1.2 1.1 2.5 1.6 4 1.6s2.8-.5 4-1.6" />
        </svg>
      </button>
      <span class="copilot-split"></span>
      <el-dropdown trigger="click" placement="bottom-end" @command="pickModel">
        <button type="button" class="copilot-caret" title="切换模型">
          <svg viewBox="0 0 12 12" aria-hidden="true">
            <path d="M2.2 4.2 6 8l3.8-3.8" />
          </svg>
        </button>
        <template #dropdown>
          <el-dropdown-menu class="ai-model-menu">
            <template v-if="models.length">
              <template v-for="group in groups" :key="group.provider">
                <el-dropdown-item disabled>{{ group.provider }}</el-dropdown-item>
                <el-dropdown-item v-for="item in group.items" :key="item.id" :command="item.id">
                  <span :class="{ current: item.id === modelId }">{{ item.label }}</span>
                </el-dropdown-item>
              </template>
            </template>
            <el-dropdown-item v-else disabled>还没有可用模型</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>

    <section v-if="panelOpen" class="ai-panel" :class="{ 'is-min': minimized }" role="dialog" aria-label="AI 助手">
      <header class="ai-head">
        <div>
          <div class="ai-title">AI 助手</div>
          <div v-if="!minimized" class="ai-sub">问选课、成绩、课表这些页面怎么用</div>
        </div>
        <div class="ai-head-actions">
          <button v-if="!minimized" type="button" class="ai-new" :disabled="sending" @click="clearChat">新对话</button>
          <button type="button" class="ai-icon-btn" :title="minimized ? '展开' : '最小化'" @click="minimized = !minimized">
            <svg v-if="!minimized" viewBox="0 0 16 16" aria-hidden="true"><path d="M3 8h10" /></svg>
            <svg v-else viewBox="0 0 16 16" aria-hidden="true"><path d="M3 10h10M8 13V6M8 6 5 9M8 6l3 3" /></svg>
          </button>
          <button type="button" class="ai-icon-btn" title="关闭" @click="closePanel">
            <svg viewBox="0 0 16 16" aria-hidden="true"><path d="M4 4l8 8M12 4 4 12" /></svg>
          </button>
        </div>
      </header>
      <div v-if="!minimized" ref="scrollBox" class="ai-body">
        <div v-if="!messages.length" class="ai-empty">
          例如：学生怎么退课？教师在哪看花名册？
        </div>
        <div v-for="(item, index) in messages" :key="index" class="ai-bubble" :class="item.role">
          {{ item.content }}
        </div>
      </div>
      <form v-if="!minimized" class="ai-form" @submit.prevent="send">
        <div class="ai-composer">
          <textarea
            v-model="draft"
            rows="3"
            placeholder="输入问题，Enter 发送"
            :disabled="sending"
            @keydown.enter.exact.prevent="send"
          ></textarea>
          <div class="ai-composer-bar">
            <el-select
              v-model="modelId"
              class="ai-model-pick"
              size="small"
              placeholder="模型"
              :disabled="!models.length || sending"
            >
              <el-option-group v-for="group in groups" :key="group.provider" :label="group.provider">
                <el-option v-for="item in group.items" :key="item.id" :label="item.label" :value="item.id" />
              </el-option-group>
            </el-select>
            <button type="submit" class="ai-send" :disabled="sending || !draft.trim()" :aria-label="sending ? '回答中' : '发送'">
              <svg viewBox="0 0 16 16" aria-hidden="true">
                <path d="M8 13V3.2M8 3.2 4.2 7M8 3.2 11.8 7" />
              </svg>
            </button>
          </div>
        </div>
      </form>
    </section>
  </div>
</template>

<script setup>
import { computed, nextTick, ref } from 'vue'
import { chatAi, listAiModels } from '@/api/ai'

const panelOpen = ref(false)
const minimized = ref(false)
const models = ref([])
const modelId = ref('')
const messages = ref([])
const draft = ref('')
const sending = ref(false)
const scrollBox = ref(null)
let loaded = false

const groups = computed(() => {
  const order = []
  const map = new Map()
  for (const item of models.value) {
    if (!map.has(item.provider)) {
      map.set(item.provider, [])
      order.push(item.provider)
    }
    map.get(item.provider).push(item)
  }
  return order.map((provider) => ({ provider, items: map.get(provider) }))
})

async function ensureModels() {
  if (loaded) return
  try {
    const res = await listAiModels()
    models.value = (res.data || []).filter((item) => item.provider === 'DeepSeek' || item.provider === '通义千问')
    loaded = true
    if (!models.value.some((item) => item.id === modelId.value)) {
      const preferred = models.value.find((item) => item.id === 'deepseek-chat') || models.value[0]
      modelId.value = preferred ? preferred.id : ''
    }
  } catch {
    loaded = false
  }
}

function closePanel() {
  panelOpen.value = false
  minimized.value = false
}

async function togglePanel() {
  if (panelOpen.value && minimized.value) {
    minimized.value = false
    return
  }
  panelOpen.value = !panelOpen.value
  minimized.value = false
  if (panelOpen.value) {
    await ensureModels()
  }
}

async function pickModel(id) {
  await ensureModels()
  modelId.value = id
  panelOpen.value = true
}

function clearChat() {
  messages.value = []
  draft.value = ''
}

async function scrollDown() {
  await nextTick()
  if (scrollBox.value) {
    scrollBox.value.scrollTop = scrollBox.value.scrollHeight
  }
}

async function send() {
  const text = draft.value.trim()
  if (!text || sending.value) return
  await ensureModels()
  if (!modelId.value) return
  messages.value.push({ role: 'user', content: text })
  draft.value = ''
  sending.value = true
  await scrollDown()
  try {
    const res = await chatAi({
      modelId: modelId.value,
      messages: messages.value.map((item) => ({ role: item.role, content: item.content }))
    })
    messages.value.push({ role: 'assistant', content: res.data.reply || '没有收到回答' })
  } catch {
    messages.value.pop()
    draft.value = text
  } finally {
    sending.value = false
    await scrollDown()
  }
}
</script>

<style scoped>
.ai-wrap {
  position: relative;
}
.copilot-btn {
  display: inline-flex;
  align-items: stretch;
  height: 32px;
  border: 1px solid #d0d7de;
  border-radius: 8px;
  background: #f6f8fa;
  overflow: hidden;
}
.copilot-btn.open {
  border-color: #0969da;
  background: #ddf4ff;
}
.copilot-main,
.copilot-caret {
  border: 0;
  background: transparent;
  cursor: pointer;
  color: #24292f;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.copilot-main {
  width: 36px;
}
.copilot-main svg {
  width: 20px;
  height: 20px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.8;
  stroke-linecap: round;
}
.copilot-main svg circle {
  fill: currentColor;
  stroke: none;
}
.copilot-split {
  width: 1px;
  background: #d0d7de;
}
.copilot-caret {
  width: 26px;
}
.copilot-caret svg {
  width: 12px;
  height: 12px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.6;
  stroke-linecap: round;
  stroke-linejoin: round;
}
.ai-panel {
  position: fixed;
  top: 64px;
  right: 16px;
  width: 380px;
  height: calc(100vh - 84px);
  background: #fff;
  border: 1px solid #d0d7de;
  border-radius: 12px;
  box-shadow: 0 12px 32px rgba(31, 35, 40, 0.16);
  z-index: 30;
  display: flex;
  flex-direction: column;
}
.ai-head,
.ai-form {
  padding: 12px 14px;
}
.ai-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  border-bottom: 1px solid #eaeef2;
}
.ai-title {
  font-weight: 700;
  color: #24292f;
}
.ai-sub {
  margin-top: 4px;
  font-size: 12px;
  color: #656d76;
}
.ai-panel.is-min {
  top: auto;
  bottom: 16px;
  height: auto;
}
.ai-head-actions {
  display: flex;
  gap: 4px;
}
.ai-icon-btn,
.ai-new {
  border: 1px solid #d0d7de;
  background: #f6f8fa;
  border-radius: 6px;
  cursor: pointer;
  color: #24292f;
}
.ai-icon-btn {
  width: 28px;
  height: 28px;
  padding: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
.ai-icon-btn svg {
  width: 14px;
  height: 14px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.6;
  stroke-linecap: round;
  stroke-linejoin: round;
}
.ai-new {
  height: 28px;
  padding: 0 10px;
}
.ai-form {
  border-top: 1px solid #eaeef2;
}
.ai-composer {
  border: 1px solid #d0d7de;
  border-radius: 12px;
  background: #fff;
}
.ai-composer-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 8px 8px 4px;
}
.ai-model-pick {
  width: 148px;
}
.ai-model-pick :deep(.el-select__wrapper) {
  background: transparent;
  box-shadow: none;
  min-height: 28px;
  padding: 0 8px;
}
.ai-body {
  flex: 1;
  overflow: auto;
  padding: 14px;
  background: #f6f8fa;
}
.ai-empty {
  color: #656d76;
  font-size: 13px;
  line-height: 1.6;
}
.ai-bubble {
  max-width: 92%;
  margin-bottom: 10px;
  padding: 8px 10px;
  border-radius: 10px;
  white-space: pre-wrap;
  line-height: 1.55;
  font-size: 14px;
}
.ai-bubble.user {
  margin-left: auto;
  background: #ddf4ff;
  color: #24292f;
}
.ai-bubble.assistant {
  background: #fff;
  border: 1px solid #eaeef2;
}

.ai-form textarea {
  width: 100%;
  resize: none;
  border: 0;
  border-radius: 12px 12px 0 0;
  padding: 10px 12px 4px;
  font: inherit;
  box-sizing: border-box;
  outline: none;
  background: transparent;
}
.ai-send {
  width: 28px;
  height: 28px;
  border: 0;
  border-radius: 50%;
  background: #24292f;
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  padding: 0;
}
.ai-send svg {
  width: 14px;
  height: 14px;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.8;
  stroke-linecap: round;
  stroke-linejoin: round;
}
.ai-send:disabled,
.ai-new:disabled {
  cursor: not-allowed;
  background: #eaeef2;
  color: #8c959f;
}
.current {
  font-weight: 700;
}
</style>
