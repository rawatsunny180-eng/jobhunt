import Card from './Card'

// The agent's steps, live while it works. Afterwards, its summary with the steps folded away.
export default function AgentProgress({ run }) {
  const running = run.status === 'RUNNING'
  const steps = (
    <ol className="space-y-2.5">
      {run.steps.map((s, i) => {
        const current = running && i === run.steps.length - 1
        return (
          <li key={i} className="animate-enter flex items-start gap-3 text-sm">
            <span className={`mt-1.5 h-2 w-2 shrink-0 rounded-full ${current ? 'animate-pulse bg-accent-2' : 'bg-accent'}`} />
            <span className={`min-w-0 break-words ${current ? '' : 'text-muted'}`}>{s}</span>
          </li>
        )
      })}
    </ol>
  )
  return (
    <Card as="section" aria-live="polite">
      <h2 className="text-lg font-semibold">
        {running ? 'The agent is working' : run.status === 'DONE' ? 'Last search' : 'The last search stopped'}
      </h2>
      <p className="mb-4 mt-0.5 break-words text-sm text-muted">{run.role} in {run.location}</p>
      {run.error && <p className="mb-4 rounded-control border border-low/40 bg-low/10 px-3 py-2 text-sm">{run.error}</p>}
      {running ? steps : (
        <>
          {run.summary && <p className="mb-4 text-sm leading-relaxed">{run.summary}</p>}
          <details>
            <summary className="cursor-pointer text-sm text-muted hover:text-text">What the agent did ({run.steps.length} steps)</summary>
            <div className="mt-3">{steps}</div>
          </details>
        </>
      )}
    </Card>
  )
}
