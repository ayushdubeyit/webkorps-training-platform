import axios from 'axios'
import { isAccessTokenExpired } from './authToken'
import { bearerAuthorization, isAuthRequest, readAuthorizationHeader, shouldInvalidateSession } from './authSession.mjs'

function resolveBaseUrl(value?: string) {
  const defaultBaseUrl = import.meta.env.DEV ? 'http://localhost:8080/api/v1' : '/api/v1'
  const base = (value?.trim() || defaultBaseUrl).replace(/\/+$/, '')
  if (/\/api\/v1$/i.test(base)) return base
  if (/\/api$/i.test(base)) return `${base}/v1`
  return `${base}/api/v1`
}

export const apiClient = axios.create({
  baseURL: resolveBaseUrl(import.meta.env.VITE_API_BASE_URL),
})

function invalidateSession() {
  localStorage.removeItem('wtp.accessToken')
  localStorage.removeItem('wtp.user')
  window.dispatchEvent(new Event('wtp:unauthorized'))
}

function safeResponseBodySummary(data: unknown) {
  if (!data || typeof data !== 'object' || Array.isArray(data)) {
    return { bodyType: data === null ? 'null' : typeof data }
  }
  const body = data as Record<string, unknown>
  const safeValue = (value: unknown) => typeof value === 'string'
    ? value.replace(/Bearer\s+\S+/gi, 'Bearer [redacted]').replace(/eyJ[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+\.[A-Za-z0-9_-]+/g, '[redacted JWT]').slice(0, 240)
    : typeof value === 'number' || typeof value === 'boolean' ? value : undefined
  return {
    bodyType: 'object',
    fields: Object.keys(body),
    status: safeValue(body.status),
    error: safeValue(body.error),
    message: safeValue(body.message),
  }
}

function requestUsedCurrentToken(error: unknown) {
  if (!axios.isAxiosError(error) || !error.config) return false
  const authorization = readAuthorizationHeader(error.config.headers)
  const currentToken = localStorage.getItem('wtp.accessToken')
  return shouldInvalidateSession(401, false, authorization, currentToken)
}

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('wtp.accessToken')
  if (!token && !isAuthRequest(config.url)) {
    invalidateSession()
    return Promise.reject(new axios.AxiosError('Your session is missing. Please sign in again.', 'ERR_NO_SESSION', config))
  }
  if (token && isAccessTokenExpired(token)) {
    invalidateSession()
    if (!isAuthRequest(config.url)) {
      return Promise.reject(new axios.AxiosError('Your session has expired. Please sign in again.', 'ERR_SESSION_EXPIRED', config))
    }
  }
  const authorization = token && !isAccessTokenExpired(token) ? bearerAuthorization(token) : null
  if (authorization) config.headers.Authorization = authorization
  return config
})

apiClient.interceptors.response.use(
  (response) => response,
  (error: unknown) => {
    if (axios.isAxiosError(error) && error.response?.status === 401) {
      const authorization = readAuthorizationHeader(error.config?.headers)
      const currentToken = localStorage.getItem('wtp.accessToken')
      const isAuthenticationRequest = isAuthRequest(error.config?.url)
      console.warn('[WTP API 401]', {
        method: error.config?.method?.toUpperCase() ?? 'UNKNOWN',
        url: error.config?.url ?? 'UNKNOWN',
        authorizationHeaderPresent: authorization !== null,
        requestTokenMatchesCurrentSession: requestUsedCurrentToken(error),
        authenticationRequest: isAuthenticationRequest,
        contentType: error.response.headers?.['content-type'] ?? null,
        responseBody: safeResponseBodySummary(error.response.data),
      })
      if (shouldInvalidateSession(error.response.status, isAuthenticationRequest, authorization, currentToken)) {
        invalidateSession()
      }
    }
    return Promise.reject(error)
  },
)
