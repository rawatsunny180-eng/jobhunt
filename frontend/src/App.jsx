import Button from './components/Button'
import GoogleSignIn from './components/GoogleSignIn'
import TopBar from './components/TopBar'
import { useAuth } from './lib/AuthContext'
import Dashboard from './pages/Dashboard'

function Welcome({ error, retry }) {
  return (
    <div className="animate-enter mx-auto flex max-w-xl flex-col items-center py-24 text-center">
      <h1 className="text-4xl font-bold leading-tight tracking-tight sm:text-5xl">
        Your DevProfile, <span className="text-brand">matched to real jobs</span>
      </h1>
      <p className="mb-8 mt-5 text-muted">
        An AI agent searches job sites, reads the postings and scores each one against your skills. Sign in with the same Google account you use in DevProfile.
      </p>
      {error ? <><p className="mb-4">{error}</p><Button onClick={retry}>Try again</Button></> : <GoogleSignIn />}
    </div>
  )
}

export default function App() {
  const { user, loading, error, restore } = useAuth()
  return (
    <>
      <TopBar />
      <main className="mx-auto max-w-[1200px] px-4 sm:px-6">
        {loading ? <p className="py-16 text-center text-muted">Loading…</p> : user ? <Dashboard /> : <Welcome error={error} retry={restore} />}
      </main>
    </>
  )
}
