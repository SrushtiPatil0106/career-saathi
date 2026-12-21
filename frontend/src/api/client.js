import axios from 'axios'

const sessionKey = 'preptoplaced'
// The new server uses a different JWT issuer. Discard tokens from the old app.
const previousKey = 'saathi'

export function current() {
  try {
    sessionStorage.removeItem(previousKey)
    return JSON.parse(sessionStorage.getItem(sessionKey) || 'null')
  } catch { return null }
}

export function remember(session) {
  if (session) sessionStorage.setItem(sessionKey, JSON.stringify(session))
  else sessionStorage.removeItem(sessionKey)
  sessionStorage.removeItem(previousKey)
}

const api = axios.create({ baseURL:'/api/v1', timeout:30000 })
api.interceptors.request.use(config => {
  const session = current()
  if (session?.token && !['/auth/register','/auth/login'].includes(config.url)) {
    config.headers.Authorization = 'Bearer ' + session.token
  }
  return config
})

api.interceptors.response.use(response => response, error => {
  const session = current()
  if (session && error.response?.status === 401 &&
      error.config?.headers?.Authorization === 'Bearer ' + session.token) {
    remember(null)
    window.dispatchEvent(new Event('preptoplaced-session-ended'))
  }
  const detail = error.response?.data?.detail
  error.message = detail || (error.response?.status === 429 ? 'Too many requests. Please wait a minute.' :
    error.response ? 'Could not complete your request. Please try again.' :
      'Unable to reach the server. Check your connection and try again.')
  return Promise.reject(error)
})
export default api
