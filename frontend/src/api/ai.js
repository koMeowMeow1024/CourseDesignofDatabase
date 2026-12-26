import request from './request'

export function listAiModels() {
  return request.get('/ai/models')
}

export function chatAi(data) {
  return request.post('/ai/chat', data, { timeout: 120000 })
}
