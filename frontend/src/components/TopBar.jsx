import { useAuth } from '../lib/AuthContext'
import Button from './Button'

export default function TopBar() {
  const { user, signOut } = useAuth()
  return (
    <header className="sticky top-0 z-40 border-b border-border bg-surface/70 backdrop-blur-md">
      <div className="mx-auto flex h-16 max-w-[1200px] items-center justify-between gap-3 px-4 sm:px-6">
        <span className="flex items-center gap-2 text-lg font-bold tracking-tight">
          <img src="/favicon.svg" alt="" className="h-8 w-8" />
          <span>Job<span className="text-brand">Hunt</span></span>
        </span>
        {user && (
          <div className="flex min-w-0 items-center gap-2">
            {user.pictureUrl && <img src={user.pictureUrl} alt="" referrerPolicy="no-referrer" className="h-8 w-8 rounded-full border border-border" />}
            <span className="hidden truncate text-sm sm:inline">{user.name || user.email}</span>
            <Button variant="ghost" onClick={() => { window.google?.accounts.id.disableAutoSelect(); signOut() }}>Sign out</Button>
          </div>
        )}
      </div>
    </header>
  )
}
