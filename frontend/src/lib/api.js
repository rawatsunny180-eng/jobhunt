// Small fetch wrapper: adds the login token and turns failures into readable messages.
const TOKEN_KEY = 'jobhunt_token'

// Backend base URL, fixed at build time. On Render set VITE_API_URL=https://<backend>.onrender.com/api.
// Locally it is empty, so calls go to /api and the Vite dev proxy (or nginx in Docker) forwards them.
export const API_BASE = (import.meta.env.VITE_API_URL || '/api').replace(/\/$/, '')

export const getToken = () => localStorage.getItem(TOKEN_KEY)
export const setToken = (t) => localStorage.setItem(TOKEN_KEY, t)
export const clearToken = () => localStorage.removeItem(TOKEN_KEY)

// AuthContext registers a function here, so a 401 anywhere signs the user out of the page.
let onUnauthorized = () => {}
export const setUnauthorizedHandler = (fn) => { onUnauthorized = fn }

export async function api(path, { method = 'GET', body } = {}) {
  const token = getToken()
  let res
  try {
    res = await fetch(`${API_BASE}${path}`, {
      method,
      headers: {
        ...(body ? { 'Content-Type': 'application/json' } : {}),
        ...(token ? { Authorization: `Bearer ${token}` } : {}),
      },
      body: body && JSON.stringify(body),
    })
  } catch {
    throw new Error("Can't reach the JobHunt server. Check that it is running.")
  }
  if (res.status === 204) return null
  const data = await res.json().catch(() => null)
  if (res.ok) return data
  if (res.status === 401 && token) {
    clearToken()
    onUnauthorized()
  }
  const err = new Error(data?.message || (res.status === 401 ? 'Please sign in again.' : 'Something went wrong. Please try again.'))
  err.status = res.status
  throw err
}
