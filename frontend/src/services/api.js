import axios from 'axios'
import { demo, mock } from './mockApi.mjs'

export const simulation = { delay: false, fail: false }
export const integrated = Boolean(window.API_BASE?.trim())
const baseURL = window.API_BASE?.trim().replace(/\/$/, '')

async function backendRequest(path, data, method) {
  try {
    if (method !== 'GET' && method !== 'HEAD') {
      const hasToken = document.cookie.split('; ').some((item) => item.startsWith('XSRF-TOKEN='))
      if (!hasToken) await axios.get(`${baseURL}/api/csrf`, { withCredentials: true, timeout: 30000 })
    }
    const csrf = document.cookie
      .split('; ')
      .find((item) => item.startsWith('XSRF-TOKEN='))
      ?.slice('XSRF-TOKEN='.length)
    return (
      await axios({
        baseURL,
        url: path,
        method,
        data,
        timeout: 30000,
        withCredentials: true,
        headers: csrf && method !== 'GET' ? { 'X-XSRF-TOKEN': decodeURIComponent(csrf) } : {},
      })
    ).data
  } catch (e) {
    const details = e.response?.data
    const message = details?.message || details?.error || details?.detail || e.message
    throw Error(message || 'Backend request failed. Please try again.')
  }
}

async function submitToBackend(draft) {
  const application = await backendRequest('/api/auth/register', {
    customer: {
      firstName: draft.firstName,
      middleName: draft.middleName || null,
      lastName: draft.lastName,
      mobileNumber: draft.mobile,
      email: draft.email,
      address: draft.address,
      pinCode: draft.postal,
      ...(draft.documentType === 'PAN' ? { panNumber: draft.documentNumber } : {}),
      ...(draft.documentType === 'Aadhaar' ? { aadhaarNumber: draft.documentNumber } : {}),
    },
    password: draft.password,
    occupation: draft.occupation,
    designation: draft.designation || 'Not provided',
    companyName: draft.company || 'Not provided',
    annualSalary: draft.income,
    existingCreditCardCount: draft.count,
  }, 'POST')
  const session = await backendRequest('/api/auth/session', undefined, 'GET')
  return {
    id: application.applicationId,
    customerId: session.customerId,
    email: session.email,
    firstName: session.firstName,
    status: application.status,
    rating: application.rating,
  }
}

function backendPath(path) {
  if (path === '/auth/login') return '/api/auth/login'
  if (path === '/auth/logout') return '/api/auth/logout'
  if (path === '/auth/session') return '/api/auth/session'
  if (path === '/auth/verify') return '/api/auth/verify'
  if (path === '/cards') return '/api/cards'
  if (path.startsWith('/applications/')) return '/api' + path
  if (path.startsWith('/cards/')) return '/api' + path
  return null
}

export async function api(path, data, method = data ? 'POST' : 'GET') {
  if (baseURL) {
    if (path === '/applications' && method === 'POST') return submitToBackend(data)
    const target = backendPath(path)
    if (target) return backendRequest(target, data, method)
    throw Error('This action is not available in the connected backend.')
  }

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

export const simulatedMail = () => demo.mail()[0]
export const expireOTP = () => demo.expireCode()
export const expireSession = () => demo.expireSession()

export function monitorSession() {
  if (!baseURL && demo.isExpired()) {
    demo.mock('POST', '/auth/logout')
    window.dispatchEvent(new Event('expired'))
  }
}
