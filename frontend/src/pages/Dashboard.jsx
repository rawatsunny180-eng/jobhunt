import { useCallback, useEffect, useState } from 'react'
import AgentProgress from '../components/AgentProgress'
import Button from '../components/Button'
import Card from '../components/Card'
import MatchCard from '../components/MatchCard'
import SearchForm from '../components/SearchForm'
import SkillGaps from '../components/SkillGaps'
import { useToast } from '../components/Toast'
import { api } from '../lib/api'

const Notice = ({ children }) => (
  <p className="rounded-control border border-fair/40 bg-fair/10 px-4 py-3 text-sm">{children}</p>
)

export default function Dashboard() {
  const toast = useToast()
  const [data, setData] = useState(null) // { status, candidate }
  const [loadError, setLoadError] = useState('')
  const [run, setRun] = useState(null)
  const [matches, setMatches] = useState([])
  const [filter, setFilter] = useState('all')

  const load = useCallback(async () => {
    setLoadError('')
    try {
      const [status, candidate, latest, list] = await Promise.all(
        ['/status', '/candidate', '/runs/latest', '/matches'].map((p) => api(p)))
      setData({ status, candidate })
      setRun(latest)
      setMatches(list)
    } catch (e) {
      setLoadError(e.message)
    }
  }, [])
  useEffect(() => { load() }, [load])

  // While a search runs, ask for its progress every 1.5 seconds. Scored jobs appear as they are saved.
  const runId = run?.id
  const running = run?.status === 'RUNNING'
  useEffect(() => {
    if (!running) return
    let stopped = false
    let timer
    const tick = async () => {
      try {
        const next = await api(`/runs/${runId}`)
        const list = await api('/matches')
        if (stopped) return
        setMatches(list)
        setRun(next)
        if (next.status !== 'RUNNING') return
      } catch {
        // a short connection problem: just ask again
      }
      if (!stopped) timer = setTimeout(tick, 1500)
    }
    timer = setTimeout(tick, 800)
    return () => { stopped = true; clearTimeout(timer) }
  }, [runId, running])

  const search = async (body) => {
    try {
      setRun(await api('/runs', { method: 'POST', body }))
    } catch (e) {
      toast.error(e.message)
    }
  }

  const hide = async (m) => {
    try {
      await api(`/matches/${m.id}`, { method: 'DELETE' })
      setMatches((list) => list.filter((x) => x.id !== m.id))
    } catch (e) {
      toast.error(e.message)
    }
  }

  // TEMPORARY (step 5): run the job sources without Gemini. Each press uses one JSearch request
  // (unless the same search ran in the last hour). Removed in step 6.
  const [devResult, setDevResult] = useState(null)
  const devSearch = async () => {
    try {
      setDevResult(await api(`/dev/search?q=${encodeURIComponent('java developer')}&city=Bengaluru&years=1`))
    } catch (e) {
      toast.error(e.message)
    }
  }

  if (loadError) {
    return (
      <Card className="mx-auto mt-16 max-w-md text-center">
        <p className="mb-4">{loadError}</p>
        <Button onClick={load}>Try again</Button>
      </Card>
    )
  }
  if (!data) return <p className="py-16 text-center text-muted">Loading your profile…</p>

  const { status, candidate } = data
  const noProfile = !candidate.skills.length && !candidate.experience.length
  const shown = filter === 'good' ? matches.filter((m) => m.score >= 70)
    : filter === 'new' ? matches.filter((m) => m.runId === runId) : matches

  return (
    <div className="space-y-6 py-8">
      <div>
        <h1 className="text-[28px] font-bold leading-tight">Find jobs that fit you</h1>
        <p className="mt-1 text-muted">
          Using {candidate.skills.length} skills from your DevProfile
          {candidate.skills.length > 0 && `: ${candidate.skills.slice(0, 6).join(', ')}${candidate.skills.length > 6 ? ' and more' : ''}`}
        </p>
      </div>

      {!status.geminiReady && <Notice>Add your Gemini key as GEMINI_API_KEY in .env, then restart JobHunt.</Notice>}
      {!status.sources.includes('JSearch') && <Notice>JSearch isn't set up, so only a few company boards are searched. Add JSEARCH_API_KEY to .env for many more jobs.</Notice>}
      {noProfile && <Notice>Your DevProfile has no skills or experience yet. Add them there for useful scores.</Notice>}

      <SearchForm running={running} disabled={!status.geminiReady} onSearch={search}
        defaults={{ role: run?.role ?? 'Java developer', location: run?.location ?? 'Bengaluru', maxYears: run?.maxYears ?? 1 }} />

      {/* TEMPORARY (step 5) */}
      <Card className="space-y-3 text-sm">
        <Button variant="secondary" onClick={devSearch}>Test sources: java developer, Bengaluru, 1 year</Button>
        {devResult && (
          <div className="space-y-2">
            <p className="text-muted">
              {['JSearch', 'Greenhouse'].map((s) => `${s}: ${devResult.jobs.filter((j) => j.source === s).length}`).join(' · ')}
              {devResult.failedSources.length > 0 && ` · Failed: ${devResult.failedSources.join(', ')}`}
            </p>
            <ul className="space-y-1">
              {devResult.jobs.map((j) => (
                <li key={j.id}>
                  [{j.source}] <a href={/^https?:\/\//.test(j.url ?? '') ? j.url : undefined} target="_blank" rel="noopener noreferrer" className="underline hover:text-accent">{j.title}</a>
                  {' '}· {j.company ?? '?'} · {j.location ?? '?'}{j.salaryMin ? ` · ₹${j.salaryMin}–${j.salaryMax}` : ''}{j.postedAt ? ` · ${j.postedAt.slice(0, 10)}` : ''}
                </li>
              ))}
            </ul>
          </div>
        )}
      </Card>

      <div className="grid items-start gap-6 lg:grid-cols-[1fr_340px]">
        <aside className="space-y-6 lg:order-2">
          {run && <AgentProgress run={run} />}
          <SkillGaps matches={matches} />
        </aside>

        <section className="min-w-0 space-y-4">
          {matches.length > 0 && (
            <div className="flex flex-wrap gap-2">
              {[['all', 'All jobs'], ['good', 'Score 70 or more'], ['new', 'Last search']].map(([key, label]) => (
                <button key={key} type="button" aria-pressed={filter === key} onClick={() => setFilter(key)}
                  className={`h-9 rounded-full border px-4 text-sm transition focus-visible:outline-2 focus-visible:outline-accent ${filter === key ? 'border-accent bg-accent/20' : 'border-border text-muted hover:text-text'}`}>
                  {label}
                </button>
              ))}
            </div>
          )}
          {shown.map((m) => <MatchCard key={m.id} match={m} isNew={m.runId === runId} onHide={hide} />)}
          {shown.length === 0 && (
            <Card className="py-12 text-center text-muted">
              {running ? 'Jobs appear here as the agent scores them.'
                : matches.length ? 'No jobs in this view.' : 'Enter a role and press Find jobs. The agent searches, reads and scores jobs for you.'}
            </Card>
          )}
        </section>
      </div>
    </div>
  )
}
