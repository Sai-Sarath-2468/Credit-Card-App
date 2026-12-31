import axios from 'axios'
import { demo, mock } from './mockApi.mjs'
export const simulation = { delay: false, fail: false }
const baseURL = window.API_BASE
export async function api(path, data, method = data ? 'POST' : 'GET') {
  if (!baseURL) {
    if (path === '/applications') await new Promise((r) => setTimeout(r, 550))
    if (simulation.delay) await new Promise((r) => setTimeout(r, 850))
    if (simulation.fail) {
      simulation.fail = false
      throw Error('Simulated outage. Retry this action.')
    }
    try {
      return mock(method, path, data)
    } catch (e) {
      if (e.status === 401) window.dispatchEvent(new Event('expired'))
      throw e
    }
  }
  try {
    return (
      await axios({ baseURL, url: path, method, data, withCredentials: true, timeout: 90000 })
    ).data
  } catch (e) {
    if (e.response?.status === 401) window.dispatchEvent(new Event('expired'))
    throw Error(e.response?.data?.message || 'Bank service unavailable. Please try again.')
  }
}

export const simulatedMail = () => demo.mail()[0]
export const expireOTP = () => demo.expireCode()
export const expireSession = () => demo.expireSession()

export function monitorSession() {
  if (!baseURL && demo.isExpired()) {
    demo.mock('POST', '/auth/logout')
    window.dispatchEvent(new Event('expired'))
  }
}
