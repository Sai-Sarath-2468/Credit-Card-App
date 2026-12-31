import axios from 'axios'
import { demo, mock } from './mockApi.mjs'

export const simulation = { delay: false, fail: false }
export const integrated = Boolean(window.API_BASE?.trim())
const baseURL = window.API_BASE?.trim().replace(/\/$/, '')
let backendCredentials = { username: 'user', password: '' }

export function setBackendCredentials(credentials) {
  backendCredentials = {
    username: credentials?.username?.trim() || 'user',
    password: credentials?.password || '',
  }
}

function authorizationHeader() {
  if (!backendCredentials.password) {
    throw Error('Enter the local Spring Boot username and password to submit this application.')
  }
  return `Basic ${btoa(`${backendCredentials.username}:${backendCredentials.password}`)}`
}

async function backendRequest(path, data, method) {
  try {
    return (
      await axios({
        baseURL,
        url: path,
        method,
        data,
        headers: { Authorization: authorizationHeader() },
        timeout: 30000,
      })
    ).data
  } catch (e) {
    if (e.response?.status === 401) {
      throw Error('Backend sign-in failed. Check the local Spring Boot username and password.')
    }
    const details = e.response?.data
    const message = details?.message || details?.error || e.message
    throw Error(message || 'Backend request failed. Please try again.')
  }
}

async function submitToBackend(draft) {
  const customer = await backendRequest(
    '/api/customers',
    {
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
    'POST',
  )

  const application = await backendRequest(
    '/api/applications',
    {
      customerId: customer.customerId,
      occupation: draft.occupation,
      designation: draft.designation || 'Not provided',
      companyName: draft.company || 'Not provided',
      annualSalary: draft.income,
      existingCreditCardCount: draft.count,
    },
    'POST',
  )

  const rating = await backendRequest(
    `/api/ratings/applications/${application.applicationId}`,
    undefined,
    'GET',
  )

  return {
    id: application.applicationId,
    customerId: customer.customerId,
    email: customer.email,
    status: application.status,
    rating,
  }
}

export async function api(path, data, method = data ? 'POST' : 'GET') {
  if (baseURL) {
    if (path === '/applications' && method === 'POST') return submitToBackend(data)
    throw Error('This backend integration currently supports customer registration and applications.')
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
