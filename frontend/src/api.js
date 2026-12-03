import axios from 'axios'
import { pinia, useSession } from './session'

export const api = axios.create({ baseURL: '/api', timeout: 12000 })
api.interceptors.request.use(config => {
  const { token } = useSession(pinia)
  if (token) config.headers.Authorization = 'Bearer ' + token
  return config
})
api.interceptors.response.use(
  response => response.data.data,
  error => {
    if (error.response?.status === 401 && error.config?.url !== '/auth/login') {
      useSession(pinia).signOut()
      window.dispatchEvent(new Event('training-session-expired'))
    }
    return Promise.reject(new Error(error.response?.data?.message ?? '服务暂时无法访问，请重试'))
  },
)
