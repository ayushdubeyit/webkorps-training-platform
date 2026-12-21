export function isAuthRequest(url) {
  return url?.includes('/auth/') ?? false
}

export function bearerAuthorization(token) {
  return token ? `Bearer ${token}` : null
}

export function readAuthorizationHeader(headers) {
  if (!headers || typeof headers !== 'object') return null
  const getter = headers.get
  const value = typeof getter === 'function'
    ? getter.call(headers, 'Authorization')
    : headers.Authorization ?? headers.authorization
  return typeof value === 'string' ? value : null
}

export function shouldInvalidateSession(status, authRequest, authorizationHeader, currentToken) {
  return status === 401
    && !authRequest
    && typeof currentToken === 'string'
    && authorizationHeader === bearerAuthorization(currentToken)
}
