import { useEffect, useRef } from 'react'
import { useAuth } from '../lib/AuthContext'
import { useToast } from './Toast'

const CLIENT_ID = import.meta.env.GOOGLE_CLIENT_ID

let onCredential
let scriptPromise
function loadGoogle() {
  scriptPromise ??= new Promise((resolve, reject) => {
    const s = document.createElement('script')
    s.src = 'https://accounts.google.com/gsi/client'
    s.async = true
    s.onload = () => {
      window.google.accounts.id.initialize({ client_id: CLIENT_ID, callback: (r) => onCredential?.(r) })
      resolve(window.google)
    }
    s.onerror = reject
    document.head.appendChild(s)
  })
  return scriptPromise
}

// Google's own button. It gives us an ID token, which the backend passes to DevProfile to check.
export default function GoogleSignIn() {
  const ref = useRef(null)
  const { signIn } = useAuth()
  const toast = useToast()

  useEffect(() => {
    if (!CLIENT_ID) return
    onCredential = ({ credential }) => signIn(credential).catch((e) => toast.error(e.message))
    let cancelled = false
    loadGoogle()
      .then((google) => {
        if (!cancelled && ref.current) {
          google.accounts.id.renderButton(ref.current, { theme: 'filled_black', size: 'large', shape: 'pill', text: 'signin_with' })
        }
      })
      .catch(() => toast.error('Could not load Google sign-in'))
    return () => { cancelled = true }
  }, [signIn, toast])

  if (!CLIENT_ID) return <p className="text-sm text-muted">Set GOOGLE_CLIENT_ID in .env, then rebuild, to turn on sign-in.</p>
  return <div ref={ref} className="min-h-11" />
}
