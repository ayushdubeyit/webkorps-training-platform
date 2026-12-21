export function isAuthRequest(url?: string): boolean
export function bearerAuthorization(token: string | null): string | null
export function readAuthorizationHeader(headers: unknown): string | null
export function shouldInvalidateSession(
  status: number,
  authRequest: boolean,
  authorizationHeader: string | null,
  currentToken: string | null,
): boolean
