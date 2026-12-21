import axios from 'axios'

export function apiErrorMessage(error: unknown) {
  if (axios.isAxiosError(error)) {
    if (error.code === 'ERR_NO_SESSION' || error.code === 'ERR_SESSION_EXPIRED') return error.message
    const data = error.response?.data as { message?: string; error?: string } | undefined
    if (data?.message) return data.message
    if (error.response?.status === 401) return 'Your session is no longer valid. Please sign in again and retry.'
    if (error.response?.status === 403) return 'Your account is not allowed to perform this action.'
    if (error.response?.status === 404) return 'The requested record was not found.'
    if (error.response?.status === 409) return 'This record conflicts with existing data.'
    if (!error.response) return 'Unable to connect to the WTP API. Check that the backend is running.'
    return `The request failed (${error.response.status}). Please try again.`
  }
  return error instanceof Error ? error.message : 'Something went wrong. Please try again.'
}
