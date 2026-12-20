import { createContext, useCallback, useContext, useState } from 'react'

const ToastContext = createContext(null)

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([])
  const show = useCallback((type, message) => {
    const id = crypto.randomUUID()
    setToasts((list) => [...list, { id, type, message }])
    setTimeout(() => setToasts((list) => list.filter((t) => t.id !== id)), 5000)
  }, [])
  const [toast] = useState(() => ({ success: (m) => show('success', m), error: (m) => show('error', m) }))

  return (
    <ToastContext.Provider value={toast}>
      {children}
      <div aria-live="polite" className="fixed inset-x-4 bottom-4 z-50 flex flex-col items-center gap-2 sm:inset-x-auto sm:right-6 sm:items-end">
        {toasts.map((t) => (
          <div key={t.id} className="animate-enter flex w-full max-w-sm items-center gap-3 rounded-control border border-border bg-surface-2 px-4 py-3 text-sm shadow-lg">
            <span className={`h-2 w-2 shrink-0 rounded-full ${t.type === 'success' ? 'bg-good' : 'bg-low'}`} />
            {t.message}
          </div>
        ))}
      </div>
    </ToastContext.Provider>
  )
}

export const useToast = () => useContext(ToastContext)
